package com.malletcrafts.interiorestimate

import android.content.Context
import com.malletcrafts.interiorestimate.pano.ClientNames
import com.malletcrafts.interiorestimate.pano.KeyBook
import com.malletcrafts.interiorestimate.pano.PublicRestore
import com.malletcrafts.interiorestimate.pano.RenameRoute
import com.malletcrafts.interiorestimate.pano.Renames
import com.malletcrafts.interiorestimate.pano.SiteRows
import com.malletcrafts.interiorestimate.pano.TourDemo
import com.malletcrafts.interiorestimate.pano.TreeKeep
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import org.json.JSONArray
import org.json.JSONObject

/**
 * The folder tree the app browses: client → SITE → project → room.
 *
 * The site level is the one ERPNext has nothing native behind — a Project
 * links straight to a Customer — and it exists because people own more than
 * one flat. A project belongs to a building, not to a person.
 *
 * Two sources, one list. ERP's `bootstrap` supplies the real clients, sites,
 * projects and the Estimate Room master; anything typed on site while there
 * was no signal is held here until `ensure_site` can turn it into masters. A
 * technician standing in an empty flat should never be blocked because the
 * office has not created the lead yet, and should never be shown two versions
 * of the same client because they were.
 *
 * Rooms are deliberately NOT invented per project. They come from the same
 * Estimate Room master the SKU codes use, so a photo files itself beside
 * YS_MB_WAR instead of beside a free-text "master bedrm" typed at 7pm.
 */
class Catalogue(context: Context) {

    private val prefs = context.getSharedPreferences("catalogue", Context.MODE_PRIVATE)

    /** For S5's own site names (S5Sites, port 62 slice A2), which the tree reads beside the masters. */
    private val appContext: Context = context.applicationContext

    data class Site(
        val client: String,
        val name: String,
        /** ERP's Mallet Site docname. Empty until this site syncs. */
        val serverId: String,
        val type: String,
        val city: String,
        /** Free text, keyed on site or at the desk. Blank until someone types one. */
        val address: String = "",
        val local: Boolean,
        /** Whether the bench's bootstrap named this site at all — which is a
         *  DIFFERENT question from whether we hold its docname, and the one
         *  that decides where a delete goes. Known-but-no-id is a bug in this
         *  app, not a local row, and Deletes.route refuses it rather than
         *  quietly removing the phone's copy. */
        val serverKnown: Boolean = false,
    ) {
        val synced: Boolean get() = serverId.isNotBlank()
    }

    data class Project(
        val client: String,
        val site: String,
        val siteId: String,
        val title: String,
        /** ERP's Project name (PROJ-0004). Empty until this site syncs. */
        val serverId: String,
        /** ERP's Customer docname. Needed to rename the client, and already
         *  in the bootstrap payload — it was simply never read. */
        val clientId: String = "",
        val jobType: String,
        // No `stage` and no `stageSince` since port 61c slice PL: the ERP site stage (mallet_stage) is
        // neither shown nor moved on the phone. The project's one state is S5's (QuoteStageSync).
        val local: Boolean,
        /** ERPNext's Project.status — Open, Completed, Cancelled. */
        val status: String = "",
        val start: String = "",
        val end: String = "",
    ) {
        val synced: Boolean get() = serverId.isNotBlank()
        /** Stable across a sync only for ERP rows; local rows key on names. */
        val key: String get() = if (synced) serverId else keyOf(client, site, title)

        /** "12 Aug → 30 Sep", or one end of it, or nothing. A range with one
         *  date missing still says more than no range at all. In [tx]: `from` and
         *  `due` keyed (app.from_x, app.due_x: "5 Oct पासून"), the range as the
         *  prototype draws it in both languages, months Latin (port 61c slice PL review). */
        fun dateRange(tx: Tx): String = when {
            start.isNotBlank() && end.isNotBlank() -> "${Catalogue.day(tx, start)} → ${Catalogue.day(tx, end)}"
            start.isNotBlank() -> tx.app_from_x(start = Catalogue.day(tx, start))
            end.isNotBlank() -> tx.app_due_x(end = Catalogue.day(tx, end))
            else -> ""
        }

        /** The word on the pill, in [tx] (app.offline, app.done, app.cancelled,
         *  app.active: "चालू" under मराठी, as the prototype's statusLabel is drawn).
         *  A project that never reached ERP says so first — that is the fact that
         *  changes what you do next. */
        fun statusLabel(tx: Tx): String = when {
            local -> tx.app_offline
            status.equals("Completed", true) -> tx.app_done
            status.equals("Cancelled", true) -> tx.app_cancelled
            status.isBlank() -> ""
            else -> tx.app_active
        }

        /** Amber, not grey: offline and cancelled are both things somebody
         *  has to act on, and an active project needs no colour at all. */
        val statusWarn: Boolean get() = local || status.equals("Cancelled", true)
    }

    data class Stage(
        val name: String,
        val phase: String,
        val sequence: Int,
        val jobTypes: List<String>,
    )

    data class Sku(val name: String, val code: String, val room: String,
                   val article: String)

    // ---- what was typed on site, before ERP knew about it ---------------

    private data class Local(
        val client: String, val site: String, val project: String,
        val siteType: String, val jobType: String,
        /** Typed on site; carried to ERP on the next sync. */
        val address: String = "",
        /** A public copy: what S5 calls the project, where this phone files it under another title (PublicRestore.apart); '' where it does not. */
        val s5Title: String = "",
    )

    /** Work the SITE said was needed, before the bench knew about it.
     *
     *  Kept beside the offline sites rather than in the capture database: it
     *  is a small list that syncs and disappears, and the captures table has
     *  no migration path worth spending on a queue that empties itself.
     *
     *  Nothing on the phone RECORDS one any more (Amit, 15 Oct 2026: "Remove
     *  both" -- the SKU sheet and its add-work row are gone). The list is
     *  kept so a SKU recorded before that update still reaches the bench:
     *  SyncWorker sends it and forgets it, the Queue shows it until then. */
    data class LocalSku(
        val deviceId: String,
        val client: String,
        val projectTitle: String,
        val projectId: String,
        val room: String,
        val articleCode: String,
        val articleName: String,
        val basis: String,
        val qty: Double?,
        val widthMm: Int?,
        val heightMm: Int?,
        val depthMm: Int?,
        val note: String,
    )

    /**
     * Whether the rooms of this phone have been listed by their client before (RoomsBack.split): kept with the rows it is
     * about, so that a backup, which carries them, carries it too. A public copy's, which takes it back when it finds that a
     * staff build ran here since.
     */
    var split: Boolean
        get() = prefs.getBoolean("split", false)
        set(v) { prefs.edit().putBoolean("split", v).commit() }

    private fun locals(): List<Local> {
        val raw = prefs.getString("local_sites", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val c = o.optString("client").trim()
            val p = o.optString("project").trim()
            if (c.isEmpty() || p.isEmpty()) null
            else Local(c,
                o.optString("site").trim().ifEmpty { DEFAULT_SITE },
                p,
                o.optString("site_type").ifEmpty { "Flat" }, // text:value a stored site type, shown through Masters.site
                o.optString("job_type").ifEmpty { JOB_NEW },
                o.optString("address"),
                o.optString("s5_title"))
        }
    }

    private fun writeLocals(list: List<Local>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject()
                .put("client", it.client).put("site", it.site)
                .put("project", it.project).put("site_type", it.siteType)
                .put("job_type", it.jobType).put("address", it.address)
                .apply { if (it.s5Title.isNotEmpty()) put("s5_title", it.s5Title) })
        }
        // a public copy's tree is these rows and nothing else: they are on disk before a capture is filed under one (RoomsBack)
        prefs.edit().putString("local_sites", arr.toString()).let { if (BuildConfig.PUBLIC_SIGNIN) it.commit() else it.apply() }
    }

    /** Remember a site typed on site. Idempotent, and case-insensitive so a
     *  second visit does not create a second folder. [s5Title]: what S5 calls
     *  a project that came back from there (RoomsBack). */
    fun addLocal(client: String, site: String, project: String,
                 siteType: String = "Flat", jobType: String = JOB_NEW, // text:value a stored site type
                 address: String = "", s5Title: String = project) {
        val c = client.trim()
        val s = site.trim().ifEmpty { DEFAULT_SITE }
        val p = project.trim()
        if (c.isEmpty() || p.isEmpty()) return
        val have = locals()
        // A second visit must not mint a second folder — but it MAY carry an
        // address or a type the first visit did not know, so an existing row
        // has its blanks filled instead of being left alone.
        val at = have.indexOfFirst { same(it.client, c) && same(it.site, s) && same(it.project, p) }
        if (at >= 0) {
            val old = have[at]
            val merged = old.copy(
                siteType = if (siteType.isNotBlank()) siteType else old.siteType,
                address = if (old.address.isBlank()) address else old.address)
            if (merged != old) writeLocals(have.toMutableList().also { it[at] = merged })
            return
        }
        writeLocals(have + Local(c, s, p, siteType, jobType, address, if (same(s5Title, p)) "" else s5Title.trim()))
    }

    /** The address typed for a site that has not reached ERP yet. */
    fun localAddress(site: String): String =
        locals().firstOrNull { same(it.site, site) }?.address ?: ""

    /** The type chosen for a site that has not reached ERP yet. */
    fun localSiteType(site: String): String =
        locals().firstOrNull { same(it.site, site) }?.siteType ?: ""

    /**
     * Correct a name that has not reached ERP yet.
     *
     * A local row is only words in this phone's preferences, so fixing one is
     * a local edit and must work with no signal at all — which is the state
     * the person is usually in when they notice the typo. The ERP-backed case
     * goes through sitephoto.rename_node instead; the caller picks by whether
     * the row still has a local copy.
     *
     * kind: "client" renames it everywhere on this phone, "site" within that
     * client, "project" within that client and site.
     */
    fun renameLocal(kind: String, client: String, site: String, project: String,
                    newName: String): Boolean {
        val n = newName.trim()
        if (n.isEmpty()) return false
        var touched = false
        val next = locals().map { l ->
            when (kind) {
                "client" -> if (same(l.client, client)) {
                    touched = true; l.copy(client = n)
                } else l
                "site" -> if (same(l.client, client) && same(l.site, site)) {
                    touched = true; l.copy(site = n)
                } else l
                "project" -> if (same(l.client, client) && same(l.site, site) &&
                    same(l.project, project)) {
                    // the person's own title from now on, for S5 too -- unless it is the one the project has here already
                    touched = true; l.copy(project = n, s5Title = if (n == l.project) l.s5Title else "")
                } else l
                else -> l
            }
        }
        if (touched) writeLocals(next)
        return touched
    }

    /**
     * Whether a row made on this phone carries the name -- what [renameLocal] would touch, asked BEFORE anything is
     * renamed (Renames.route's `hasLocalRow`, port 62 slice A2). The local branch used to report success without
     * checking that a row was there (audit R3): "(no site)", the demo's rows and a site whose row was pruned all
     * closed the dialog onto an empty folder with the new name, the old one still listed.
     */
    fun hasLocal(kind: String, client: String, site: String, project: String): Boolean = locals().any { l ->
        when (kind) {
            "client" -> same(l.client, client)
            "site" -> same(l.client, client) && same(l.site, site)
            "project" -> same(l.client, client) && same(l.site, site) && same(l.project, project)
            else -> false
        }
    }

    /**
     * Drop a local row and everything filed under it.
     *
     * forgetLocal below is the SYNC case and is project-shaped: one row has
     * reached the bench, so that row goes. This is the DELETE case, where a
     * site must take its projects with it — leaving them behind would show a
     * project under a site that no longer exists, which the tree draws as an
     * orphan nobody can reach or remove.
     *
     * Local only. Whether the bench copy also goes is delete_node's decision,
     * and it has guards this cannot see.
     */
    fun removeLocal(kind: String, client: String, site: String, project: String) {
        writeLocals(locals().filterNot { l ->
            when (kind) {
                "client" -> same(l.client, client)
                "site" -> same(l.client, client) && same(l.site, site)
                "project" -> same(l.client, client) && same(l.site, site) &&
                    same(l.project, project)
                else -> false
            }
        })
    }

    /**
     * Drop local rows the SERVER's masters now cover — and no others.
     *
     * Amit, 2026-09-25, from a client's flat: "after creation of a client and
     * storing its repair work, the client got vanished itself."
     *
     * WHAT USED TO HAPPEN. The sync worker fetched masters FIRST, then looped
     * over the queue; a capture from a new site called ensureSite(), which
     * created the client on the bench, and the row was forgotten on the spot
     * because "ERP has it now". But the masters in hand were fetched BEFORE
     * that client existed, so they did not contain her. The local row was
     * gone and the server row had not arrived — and the client vanished from
     * the tree until some later sync's bootstrap happened to succeed. With
     * the bootstrap wrapped in runCatching, a failed one meant she stayed
     * invisible indefinitely. Re-creating her by hand is what then produced
     * work appearing twice.
     *
     * The deletion was never needed. projects() ALREADY hides a local row
     * when an ERP project of the same name exists, at that site or any other.
     * So this prune uses the SAME predicate that hides them: a row can only
     * be removed once something is definitely covering it, which makes a
     * failed refresh cost a duplicate for one sync rather than a client
     * nobody can find on site.
     */
    fun pruneLocalsCoveredBy(masters: JSONObject?) {
        val erp = erpProjects(masters)
        if (erp.isEmpty()) return          // nothing to be covered BY
        val atSite = erp.map { keyOf(it.client, it.site, it.title) }.toSet()
        val anySite = erp.map { keyOf(it.client, "", it.title) }.toSet()
        writeLocals(locals().filterNot {
            keyOf(it.client, it.site, it.project) in atSite ||
                keyOf(it.client, "", it.project) in anySite
        })
    }

    // ---- which rooms this site actually has ------------------------------

    /**
     * The rooms in scope at one project, or empty meaning "not chosen yet".
     *
     * Amit, 2026-09-25: "though it gives more rooms and ability to add a room.
     * once we visit the site, rooms are fixed and need to see other
     * unnecessary rooms (it could be due to work is not required on these
     * rooms or those rooms are not available at all in that site)."
     *
     * This is the bill for expanding the master from thirteen rooms to
     * twenty-nine four days ago. The master has to cover a 5 BHK row house
     * because some job somewhere needs Toilet 5 and a Car Porch; a two-bedroom
     * flat needs eight of those names and is actively hindered by the other
     * twenty-one. Both are true, and the master was the wrong place to
     * reconcile them -- the scope belongs to the SITE, which is the only thing
     * that knows which rooms exist in it.
     *
     * Empty is deliberately "show everything" rather than "show nothing", so
     * every project that existed before this behaves exactly as it did.
     */
    fun roomScope(client: String, site: String): Set<String> {
        val raw = prefs.getString(scopeKey(client, site), null)
            ?: migrateProjectScope(client, site) ?: return emptySet()
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { arr.optString(it).ifBlank { null } }.toSet()
    }

    fun setRoomScope(client: String, site: String, rooms: Set<String>) {
        val arr = JSONArray()
        rooms.sorted().forEach { arr.put(it) }
        prefs.edit().putString(scopeKey(client, site), arr.toString()).apply()
    }

    /**
     * What the grid should draw: the chosen rooms, ALWAYS including any room
     * that already has captures on this phone.
     *
     * The union is not a nicety. A room hidden while holding photographs is
     * work nobody can find, which is the same failure as the client that
     * vanished from this tree on the same day -- and it would be caused here
     * by a tick somebody cleared by accident rather than by a sync race.
     * Scope narrows the PICKER; it can never hide what is already filed.
     */
    fun roomsInScope(
        all: List<String>,
        client: String, site: String,
        siteType: String = "",
        hasCaptures: (String) -> Boolean,
    ): List<String> {
        // NOTHING CHOSEN MEANS THE SITE'S OWN PRESET, NOT THE MASTER (Amit,
        // 2026-10-10: "its very annoying to see 31 rooms unnecessarily on apk.
        // rooms master list is just convince. set by default 2 bhk for existing
        // projects"). The master is the menu, never the default: a site nobody
        // has narrowed shows a 2 BHK of its type (a Flat when the type is not
        // a preset), plus any room already holding photos.
        val chosen = roomScope(client, site).ifEmpty { defaultScope(siteType) }
        return all.filter { it in chosen || hasCaptures(it) }
    }

    /**
     * The site's chosen rooms follow its name (audit R7, port 62 slice A2): the list is keyed by the site's NAME, so a
     * rename that landed left it behind and the rooms grid fell back to the 2 BHK preset, the chooser asking again.
     * Read through [roomScope], so a list still kept per project (before 2026-10-10) is migrated first. A site that
     * already has its own list under the new name keeps it. A change of case or spacing alone is the same key.
     * [leave] false gives [to] the list and keeps it under [from] too: something is still listed under the old name
     * (the A2 review, finding 2 -- one project of two took the name), and that site keeps its rooms.
     */
    fun moveRoomScope(client: String, from: String, to: String, leave: Boolean = true) {
        if (same(from, to)) return
        val rooms = roomScope(client, from)
        val there = roomScope(client, to)
        val ed = prefs.edit()
        if (rooms.isNotEmpty() && there.isEmpty()) {
            val arr = JSONArray()
            rooms.sorted().forEach { arr.put(it) }
            ed.putString(scopeKey(client, to), arr.toString())
        }
        if (leave) ed.remove(scopeKey(client, from))
        ed.apply()
    }

    /** The tree's projects as Renames.scopeSteps reads them: each one's S5 project id ('' for a row only this phone holds), client and site. */
    fun placed(masters: JSONObject?): List<Renames.Placed> =
        projects(masters).map { Renames.Placed(it.serverId, it.client, it.site) }

    /**
     * THE CHOSEN ROOMS FOLLOW THE NAME S5 GIVES A SITE, WHEREVER THAT NAME COMES FROM (the A2 review, finding 2;
     * audit R7). Called by S5Sites.takeList, the one place S5's names are written, with what Renames.scopeSteps
     * found between the tree before the write and after it -- so another phone's rename heard by a list read, a
     * 409's name as stored and "1 of 2" move the rooms exactly as this phone's own completed Save does. Every list
     * is given to its new name first, and only then is an old name's own list dropped where nothing is listed
     * under it any more: two projects of one site that S5 names differently both get the rooms.
     */
    fun followS5Names(steps: List<Renames.ScopeStep>) {
        for (s in steps) moveRoomScope(s.client, s.from, s.to, leave = false)
        for (s in steps) if (s.leave) moveRoomScope(s.client, s.from, s.to)
    }

    // ---- the client's name is S5's (port 63 slice 5, 24 Nov 2026; the rules are :pano's ClientNames) ----------

    /** The rooms chosen for [from]'s [site] are [to]'s [site]'s as well, where that has no list of its own. [leave] false keeps the old client's list: a project of it may still be listed there. */
    fun copyScope(from: String, to: String, site: String, leave: Boolean) {
        if (same(from, to) || site.isBlank()) return
        val rooms = roomScope(from, site)
        if (rooms.isNotEmpty() && roomScope(to, site).isEmpty()) setRoomScope(to, site, rooms)
        if (leave) prefs.edit().remove(scopeKey(from, site)).apply()
    }

    /**
     * ONE PROJECT'S ROWS FOLLOW THE CLIENT NAME S5 HOLDS FOR IT (ClientNames.steps; called by S5Clients, the one place
     * S5's client names are written): the row made on this phone for [from]'s [title] is [to]'s, and the rooms chosen
     * for its site -- and for [site], where the tree listed the project -- are [to]'s as well. The old client keeps
     * its own lists: other projects may still be listed under it.
     */
    fun followClient(from: String, title: String, to: String, site: String) {
        val n = to.trim()
        if (n.isEmpty() || same(from, n)) return
        val sites = LinkedHashSet<String>()
        if (site.isNotBlank()) sites.add(site)
        var touched = false
        val next = locals().map { l ->
            if (same(l.client, from) && same(l.project, title)) {
                touched = true
                sites.add(l.site)
                l.copy(client = n)
            } else l
        }
        if (touched) writeLocals(next)
        for (s in sites) copyScope(from, n, s, leave = false)
    }

    /**
     * EVERY PROJECT OF THE CLIENT TOOK THE NAME ON S5 (ClientRename.finish): what this phone still keeps under [from]
     * -- the rows made here and never sent, and the rooms chosen for their sites and for [sites], the client's sites
     * as the tree listed them -- is [to]'s. Nothing of the old name stays behind.
     */
    fun renameClientHere(from: String, to: String, sites: List<String>) {
        val n = to.trim()
        if (n.isEmpty()) return
        val all = (sites + locals().filter { same(it.client, from) }.map { it.site }).distinct()
        renameLocal("client", from, "", "", n)
        for (s in all) copyScope(from, n, s, leave = true)
    }

    /**
     * ...and every row of [masters] that names the client [from] names [to]: the bootstrap's `sites` rows and the
     * project entries' `customer_name` -- the NAME only, never `customer`, the ERP Customer id. S5's own name still
     * wins wherever S5 holds one. Returns whether anything changed; the caller saves the masters.
     */
    fun renameClientRows(masters: JSONObject, from: String, to: String): Boolean {
        var touched = false
        for (list in listOf("sites", "projects")) {
            val arr = masters.optJSONArray(list) ?: continue
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("customer_name")
                if (name.isBlank() || !same(name, from) || name == to) continue
                o.put("customer_name", to)
                touched = true
            }
        }
        return touched
    }

    /** The rooms a site starts with: its type's preset at 2 BHK. */
    fun defaultScope(siteType: String): Set<String> {
        val type = com.malletcrafts.interiorestimate.pano.FlatPresets.TYPES
            .firstOrNull { it.equals(siteType.trim(), true) } ?: "Flat" // text:value a stored site type
        return com.malletcrafts.interiorestimate.pano.FlatPresets.rooms(type, 2).toSet()
    }

    /**
     * Keyed by the SITE, not the project (Amit, 2026-10-10: "site type should
     * be shown when i select site not project"). Which rooms exist is a fact
     * about the flat, so every project at one site shares one list, and the
     * chooser opens when the site is picked rather than once per project.
     */
    private fun scopeKey(client: String, site: String) =
        "room_scope:" + keyOf(client, site, "")

    /**
     * One-time move of a list chosen before 2026-10-10, when it was kept per
     * project under `room_scope:client|site|project`. The first non-empty one
     * at the site becomes the site's list and is written under the site key,
     * so this runs once per site and never again.
     */
    private fun migrateProjectScope(client: String, site: String): String? {
        val prefix = scopeKey(client, site)
        val old = prefs.all.entries.firstOrNull { (k, v) ->
            k.startsWith(prefix) && k != prefix && v is String && v != "[]"
        }?.value as? String ?: return null
        prefs.edit().putString(prefix, old).apply()
        return old
    }

    // ---- work recorded on site ------------------------------------------

    fun localSkus(): List<LocalSku> {
        val raw = prefs.getString("local_skus", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("device_id").trim()
            if (id.isEmpty()) return@mapNotNull null
            LocalSku(
                deviceId = id,
                client = o.optString("client"),
                projectTitle = o.optString("project_title"),
                projectId = o.optString("project"),
                room = o.optString("room"),
                articleCode = o.optString("article_code"),
                articleName = o.optString("article_name"),
                basis = o.optString("basis").ifEmpty { BASIS_NOS },
                qty = if (o.has("qty")) o.optDouble("qty") else null,
                widthMm = if (o.has("w")) o.optInt("w") else null,
                heightMm = if (o.has("h")) o.optInt("h") else null,
                depthMm = if (o.has("d")) o.optInt("d") else null,
                note = o.optString("note"))
        }
    }

    private fun writeLocalSkus(list: List<LocalSku>) {
        val arr = JSONArray()
        list.forEach { k ->
            val o = JSONObject()
                .put("device_id", k.deviceId).put("client", k.client)
                .put("project_title", k.projectTitle).put("project", k.projectId)
                .put("room", k.room).put("article_code", k.articleCode)
                .put("article_name", k.articleName).put("basis", k.basis)
                .put("note", k.note)
            k.qty?.let { o.put("qty", it) }
            k.widthMm?.let { o.put("w", it) }
            k.heightMm?.let { o.put("h", it) }
            k.depthMm?.let { o.put("d", it) }
            arr.put(o)
        }
        prefs.edit().putString("local_skus", arr.toString()).apply()
    }

    fun forgetLocalSku(deviceId: String) {
        writeLocalSkus(localSkus().filterNot { it.deviceId == deviceId })
    }

    /** What this project has recorded on site and not yet sent. */
    fun localSkusOf(projectTitle: String): List<LocalSku> =
        localSkus().filter { same(it.projectTitle, projectTitle) }

    /** Offline sites AND offline SKUs — both are work the bench has not seen,
     *  and the Queue badge must never be optimistic about either. */
    fun pendingCount(): Int = locals().size + localSkus().size

    /** What was typed for this client and project while there was no signal.
     *
     *  The site is looked up here rather than stored on the capture row on
     *  purpose: the captures table has no migration path (onUpgrade is a
     *  no-op), so adding a column would take out every phone that already has
     *  a queue on it. The catalogue is a preference blob and can grow freely. */
    fun localSiteFor(client: String, project: String): String =
        locals().firstOrNull { same(it.client, client) && same(it.project, project) }
            ?.site ?: ""

    /**
     * What S5 calls this client's [project] of the phone's own: its title here, unless it had to be filed under another
     * (PublicRestore.apart). Every record of its rooms takes it from here, a new room's too. Null when the phone has no such row.
     */
    fun titleFor(client: String, project: String): String? =
        locals().firstOrNull { same(it.client, client) && same(it.project, project) }
            ?.let { it.s5Title.ifEmpty { project } }

    /**
     * PUTS THE PROJECT THAT S5 CALLS [called] AT [site] ('' : it has none) ON THE LIST, where the [client] has none of that
     * name and place yet (PublicRestore.apart). Its row holds both, and every record of its rooms takes them from there. The
     * answer is the title it has here.
     */
    fun place(masters: JSONObject?, client: String, site: String, called: String): String {
        val at = site.ifEmpty { NO_SITE }
        val title = PublicRestore.apart(called, at, projects(masters).filter { same(it.client, client) }
            .map { PublicRestore.Filed(it.title, it.site, titleFor(it.client, it.title) ?: it.title) })
        addLocal(client, at, title, siteType = "", s5Title = called) // one that is here already keeps the type it has
        return title
    }

    fun localJobTypeFor(client: String, project: String): String =
        locals().firstOrNull { same(it.client, client) && same(it.project, project) }
            ?.jobType ?: ""

    // ---- the merged tree -------------------------------------------------

    private fun erpProjects(masters: JSONObject?): List<Project> {
        val arr = masters?.optJSONArray("projects") ?: return emptyList()
        // ONE SOURCE FOR A SITE'S NAME (port 62 slice A2; audit R4). S5 keeps each project's site name, and where it
        // holds one that is the name shown -- read from S5Sites, which every list read and every answer to a rename
        // feeds, so a rename is on screen the moment S5 answers and no bootstrap can bring an older name back.
        val s5 = S5Sites.all(appContext)
        // ONE SOURCE FOR A CLIENT'S NAME TOO (port 63 slice 5, 24 Nov 2026): S5 keeps each project's client name, and
        // where it holds one that is the client the project is listed under, BEFORE the name the masters entry
        // carries (a bootstrap's, this phone's own capture's, the bucket) -- so a phone with nothing of its own, after
        // a reinstall, lists each S5 project under its client. A project S5 holds no name for is read as it was.
        val s5Clients = S5Clients.all(appContext)
        val rows = locals()
        val out = mutableListOf<Project>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val client = ClientNames.nameOf(s5Clients[o.optString("project")]?.site,
                o.optString("customer_name").ifBlank { o.optString("customer") })
            val title = o.optString("title").ifBlank { o.optString("project") }
            if (client.isBlank() || title.isBlank()) continue
            // A project only S5 lists has no site of its own in the masters (S5Masters.fetch no longer stamps one in):
            // where S5 holds no name for it either, it is the name this phone's own row gives it.
            val own = if (o.optBoolean(S5Masters.FROM_S5))
                rows.firstOrNull { same(it.client, client) && same(it.project, title) }?.site.orEmpty() else ""
            out.add(Project(
                client = client,
                // A project the office made before the site level existed has
                // no site. It is filed under one named bucket rather than
                // dropped: an invisible project is worse than an awkward folder.
                site = SiteRows.nameOf(s5[o.optString("project")]?.site, o.optString("site_name"), own).ifBlank { NO_SITE },
                siteId = o.optString("site"),
                title = title,
                serverId = o.optString("project"),
                clientId = o.optString("customer"),
                jobType = o.optString("job_type").ifBlank { JOB_NEW },
                local = false,
                status = o.optString("status"),
                start = o.optString("start"),
                end = o.optString("end")))
        }
        return out
    }

    fun projects(masters: JSONObject?): List<Project> {
        val erp = erpProjects(masters)
        val seen = erp.map { keyOf(it.client, it.site, it.title) }.toMutableSet()
        // A local row also loses to an ERP project of the same name at ANY
        // site: the office's record beats the site's memory of where it was.
        val erpTitles = erp.map { keyOf(it.client, "", it.title) }.toSet()
        val out = erp.toMutableList()
        for (l in locals()) {
            if (keyOf(l.client, l.site, l.project) in seen) continue
            if (keyOf(l.client, "", l.project) in erpTitles) continue
            out.add(Project(l.client, l.site, "", l.project, "",
                clientId = "", jobType = l.jobType, local = true))
            seen.add(keyOf(l.client, l.site, l.project))
        }
        // THE DEMO FLAT (port 61c §31; ch55, approved with v55): in Browse WHILE THE HELP TOURS
        // ARE ON, as Demo Client is on the prototype — appended HERE, never written into
        // locals(), so no sync leg ever sees it (the locals are what the ERP leg pushes).
        // TourDemo is the one is-this-the-demo rule; every sync entry point refuses its rows
        // through it. It exists only for the tours, so with them off it is not a row of the
        // tree (TreeKeep.demoListed, whose default is Features.HELP_TOURS; port 63 slice F4a --
        // Amit, 23 Nov 2026: "get rid of any other clients", and this was a third on a phone
        // that has two). What a phone seeded while they were on stays in its store, untouched.
        if (TreeKeep.demoListed() && out.none { TourDemo.isDemoProject(it.client, it.title) })
            out.add(Project(TourDemo.CLIENT, TourDemo.SITE, "", TourDemo.PROJECT, "",
                clientId = "", jobType = JOB_NEW, local = true))
        return out.sortedWith(compareBy({ it.client.lowercase() },
            { siteOrder(it.site) }, { it.site.lowercase() }, { it.title.lowercase() }))
    }

    fun clients(masters: JSONObject?): List<String> =
        // Projects first, then anyone who owns a site with no projects on it.
        // Built from projects alone this list dropped a client the moment its
        // last project went, hiding every site underneath — the same hole as
        // sitesOf, one level up.
        projects(masters).let { all ->
            (all.map { it.client } + serverSites(masters, all).owners.values.filter { it.isNotBlank() })
                .distinctBy { it.lowercase() }.sorted()
        }

    fun sitesOf(masters: JSONObject?, client: String): List<Site> {
        val all = projects(masters)
        val mine = all.filter { same(it.client, client) }
        val typeOf = locals().associate { key(it.site) to it.siteType }
        val addrOf = locals().associate { key(it.site) to it.address }
        val listed = serverSites(masters, all)
        val erp = listed.rows
        val grouped = LinkedHashMap<String, MutableList<Project>>()
        for (p in mine) grouped.getOrPut(key(p.site)) { mutableListOf() }.add(p)
        // A SITE WITH NO PROJECTS IS STILL A SITE. The tree was built purely
        // from projects, so a site whose projects were all deleted stopped
        // rendering — and a row nobody can see is a row nobody can delete or
        // rename. It produced its first orphan on 2026-08-26: MEST-SITE-0002
        // outlived its only project and became unreachable from the phone.
        //
        // The same hole runs the other way, which is the commoner case: a
        // site created at the DESK has no projects until someone adds one, so
        // it was invisible on the phone exactly when a technician standing at
        // it needed to pick it.
        // Each row under the name it is LISTED under (SiteRows.listed): its own, or S5's where S5 renamed the site.
        for (k in erp.keys) {
            if (!k.startsWith(key(client) + "\u0000")) continue
            val n = listed.names[k].orEmpty()
            if (n.isNotEmpty()) grouped.getOrPut(key(n)) { mutableListOf() }
        }
        return grouped.map { (k, ps) ->
            Site(
                client = client,
                // ps may be EMPTY now (a site with no projects), so the name
                // comes from the server row when there is no project to ask.
                name = ps.firstOrNull()?.site
                    ?: listed.names[siteKey(client, k)].orEmpty().ifEmpty { k },
                // ERP'S OWN ANSWER FIRST. This used to infer the docname from
                // the site's PROJECTS, which meant a site whose projects were
                // absent from the tree — cancelled, filtered, or simply not
                // synced yet — came out with a blank server id and was treated
                // as a row that had never left the phone.
                //
                // Amit, 2026-08-24, deleting exactly such a site: it vanished
                // from the tree, the server was never called, and the record
                // was still there three days later with an untouched modified
                // timestamp. The app said "Removed from this phone", which was
                // true and read as "deleted". Confirmed 2026-08-25 by pulling
                // to refresh — the row came straight back.
                //
                // The bootstrap has always sent a `sites` array naming each
                // site outright. Nothing needed inferring.
                serverId = erp[siteKey(client, k)]
                    ?.optString("name").orEmpty()
                    .ifEmpty { ps.firstOrNull { it.siteId.isNotBlank() }?.siteId ?: "" },
                // ERP first, the phone's own note second: the office's record
                // beats the site's memory of it, which is the same order the
                // sync uses when it refuses to overwrite a filled field.
                type = erp[siteKey(client, k)]?.optString("site_type").orEmpty().ifEmpty { typeOf[k] ?: "" },
                city = erp[siteKey(client, k)]?.optString("city").orEmpty(),
                address = erp[siteKey(client, k)]?.optString("site_address").orEmpty()
                    .ifEmpty { addrOf[k] ?: "" },
                // A site shows the offline badge when ANYTHING under it has
                // not reached ERP. A folder that says synced while one project
                // inside it never left the phone is the lie that loses a
                // capture, so the badge is pessimistic on purpose.
                //
                // That pessimism is exactly why `local` must not route a
                // delete: a server site holding one unsynced project is
                // local=true and is emphatically not a local row.
                local = ps.any { it.local },
                serverKnown = erp.containsKey(siteKey(client, k)))
        }.sortedWith(compareBy({ siteOrder(it.name) }, { it.name.lowercase() }))
    }

    fun projectsOf(masters: JSONObject?, client: String, site: String): List<Project> =
        projects(masters).filter { same(it.client, client) && same(it.site, site) }

    // ---- a site renamed through S5 (port 62 slice A2) --------------------

    /**
     * The S5 projects of one site: one `PUT …/site` goes to each, with that project's own base. They are the projects
     * the tree lists under the site whose id S5's list has named (S5Sites holds a name for each, blank included) --
     * and the projects MADE ON THIS PHONE under it that S5 holds under their phone-minted key (S5Auth.localKey, the
     * same hash of client|site|title the upload minted) and still names as this site, or not at all. The second half
     * is what keeps a site S5's while nobody is signed in: sign-out drops the projects only S5 listed from the masters
     * (S5Masters.forget), the phone's own row shows again in their place, and without it the rename would fall to that
     * row -- a local rename of a site S5 holds, undone by the next sign-in. With it the dialog says to sign in.
     * The key of such a row is the one this phone REMEMBERS for it ([keyOfRow]), not one worked out from its names.
     */
    fun s5ProjectsOf(masters: JSONObject?, client: String, site: String): List<String> {
        val listed = projectsOf(masters, client, site).map { it.serverId }
            .filter { it.isNotBlank() && S5Sites.held(appContext, it) != null }
        val book = S5Keys.book(appContext)
        val minted = locals().filter { same(it.client, client) && same(it.site, site) }
            .map { keyOfRow(book, it.client, it.site, it.project) }
            .filter { id -> S5Sites.held(appContext, id)?.let { it.site.isBlank() || same(it.site, site) } == true }
        return (listed + minted).distinct()
    }

    /**
     * THE S5 KEY OF A ROW MADE ON THIS PHONE: the key this phone REMEMBERS for its client and title (S5Keys; the rule
     * is :pano's KeyBook) -- and, for a row no capture has been keyed for yet, the key its first capture will be
     * given, which is the hash of its names as they stand (S5Auth.localKey: what S5Auth.keyFor mints, and remembers
     * from then on). The ONE place the tree asks what such a row is called on S5 (the review of F4; DESIGN-tree.md
     * §10): asked of the names alone, a row that had been moved to another site, or whose site had been renamed, no
     * longer gave the key S5 holds it under.
     */
    private fun keyOfRow(book: KeyBook.Book, client: String, site: String, title: String): String =
        KeyBook.keyFor(book, client, title) ?: S5Auth.localKey(client, site, title)

    /**
     * WHETHER S5 MAY HOLD SOMETHING OF THIS SITE -- asked only while S5's list has not been read on this phone
     * (S5Sites.heard false; the A2 review, finding 1), when "S5Sites names no project of it" says nothing. A project
     * the tree lists under it carries a server id (S5 keys a project by that id once a capture of it is uploaded),
     * or a capture of it carries a project id -- it has gone up, or is about to, under that id. The site of such a
     * capture is read where a phone-minted key takes it from, the phone's own row for its client and title
     * (S5Auth.keyFor); a capture of a listed project is already covered by its project's server id. Never the
     * demo's captures. A site with neither was made on this phone and never sent: S5 cannot hold it.
     */
    fun mayBeOnS5(masters: JSONObject?, captures: List<CaptureStore.Capture>, client: String, site: String): Boolean =
        projectsOf(masters, client, site).any { it.serverId.isNotBlank() } ||
            captures.any { c ->
                c.project.isNotBlank() && !TourDemo.isDemoProject(c.customerName, c.projectTitle) &&
                    same(c.customerName, client) && same(localSiteFor(c.customerName, c.projectTitle), site)
            }

    /**
     * WHETHER S5 HOLDS SOMETHING OF A ROW, OR IS BEING SENT SOMETHING OF IT (port 63 slice F4b) -- asked for the row a
     * rename or a delete is aimed at: a "client" with everything under it, a "site" of that client, or one "project" at
     * that client and site. The rule is :pano's (Renames.onS5); this gathers what it asks with:
     *  - CARRIED ids: the server id of every project the tree lists under the row, and the project id of every capture
     *    of the row -- a capture's site read where its key was minted from, the phone's own row for its client and title
     *    ([localSiteFor]). Never the demo's captures;
     *  - DERIVED keys: what each row made on this phone under it is called on S5 -- the key this phone remembers for
     *    it ([keyOfRow]) -- which counts only where S5's list has named it: the project made here that S5 holds, while
     *    nobody is signed in and the masters no longer list it;
     *  - LISTED: S5Sites holds a name for the id, blank included.
     * True: a client or a project is not renamed on the phone alone (Renames.route), and a site or a project is not
     * "removed from this phone" as though S5 did not hold it (Deletes.route).
     */
    fun onS5(masters: JSONObject?, captures: List<CaptureStore.Capture>, kind: String,
             client: String, site: String, project: String): Boolean =
        s5Ties(masters, captures, kind, client, site, project).keys.isNotEmpty()

    /**
     * What ties a row to S5, gathered ONCE for the rename's route ([onS5]) and the delete's (Deletes.Tie):
     * [keys] the S5 project ids the answer rests on (Renames.heldKeys: none means nothing of the row is on S5), and
     * [captures] whether a capture of the row is on this phone AT ALL -- keyed or not, sent or not.
     */
    class S5Ties(val keys: List<String>, val captures: Boolean)

    /**
     * [onS5]'s gathering, with what a DELETE also needs (the review of F4, 23 Nov 2026; DESIGN-tree.md §10): the keys
     * themselves, so S5's list can be asked about exactly those; and whether any photo of the row is still on this
     * phone, because only a row with none can be judged by a list (a capture may still be on its way up).
     * A DERIVED key is the key the phone REMEMBERS for the row ([keyOfRow]). A capture counts as the row's where its
     * client, site and title are the row's (its site read from the phone's own row, [localSiteFor]) -- and, for the
     * photo count alone, also where it is a capture of a project the tree lists under the row, by that project's id or
     * its client and title: a project S5 lists may have no row of this phone's to read a site from, and its photos are
     * the row's all the same. Never the demo's captures.
     */
    fun s5Ties(masters: JSONObject?, captures: List<CaptureStore.Capture>, kind: String,
               client: String, site: String, project: String): S5Ties {
        fun mine(c: String, s: String, p: String): Boolean = when (kind) {
            "client" -> same(c, client)
            "site" -> same(c, client) && same(s, site)
            "project" -> same(c, client) && same(s, site) && same(p, project)
            else -> false
        }
        val book = S5Keys.learn(appContext, captures)
        val under = projects(masters).filter { mine(it.client, it.site, it.title) }
        val real = captures.filter { c -> !TourDemo.isDemoProject(c.customerName, c.projectTitle) }
        val carried = under.map { it.serverId } +
            real.filter { c -> mine(c.customerName, localSiteFor(c.customerName, c.projectTitle), c.projectTitle) }.map { it.project }
        val derived = locals().filter { mine(it.client, it.site, it.project) }
            .map { keyOfRow(book, it.client, it.site, it.project) }
        val held = S5Sites.all(appContext)
        val photos = real.any { c ->
            mine(c.customerName, localSiteFor(c.customerName, c.projectTitle), c.projectTitle) || under.any { p ->
                (c.project.isNotBlank() && c.project == p.serverId) || (same(c.customerName, p.client) && same(c.projectTitle, p.title))
            }
        }
        return S5Ties(Renames.heldKeys(carried, derived) { id -> held.containsKey(id) }, photos)
    }

    /**
     * AUDIT R9, for a site: a capture of this site queued or uploaded under a phone-minted S5 key ("S5-…", a hash of
     * client|site|title, re-derived and never stored) that the masters do not list yet. Renamed now, the site's next
     * capture would mint a NEW hash -- two S5 projects with one title. The site of a capture is read where its key
     * was minted from: the phone's own row for its client and title (S5Auth.keyFor).
     */
    fun hasUnlistedCapture(masters: JSONObject?, captures: List<CaptureStore.Capture>, client: String, site: String): Boolean {
        val listed = HashSet<String>()
        masters?.optJSONArray("projects")?.let { ps ->
            for (i in 0 until ps.length()) ps.optJSONObject(i)?.optString("project")?.let { listed.add(it) }
        }
        return captures.any { c ->
            S5Auth.isLocalKey(c.project) && c.project !in listed &&
                same(c.customerName, client) && same(localSiteFor(c.customerName, c.projectTitle), site)
        }
    }

    /**
     * THE OLD NAME MUST NOT STAY BEHIND (the plan critic's finding 2): the rename step's masters half. Every row of
     * [masters] that says [client]'s site is called [from] says [to] -- the bootstrap's `sites` row (its docname,
     * type, city and address stay with the site) and the `site_name` of each of that client's project entries, so a
     * project S5 does not list yet follows its site on this phone and goes up under the new name. S5's own name still
     * wins wherever S5 holds one. Returns whether anything changed; the caller saves the masters.
     */
    fun renameSiteRows(masters: JSONObject, client: String, from: String, to: String): Boolean {
        var touched = false
        for (list in listOf("sites", "projects")) {
            val arr = masters.optJSONArray(list) ?: continue
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val owner = o.optString("customer_name").ifBlank { o.optString("customer") }
                val name = o.optString("site_name")
                if (name.isBlank() || !same(owner, client) || !same(name, from)) continue
                o.put("site_name", to)
                touched = true
            }
        }
        return touched
    }

    // ---- one project, one site (port 63 slice F4c) ------------------------

    /**
     * The project a dialog's target IS, as the tree lists it NOW: by its server id where it carries one; else by client,
     * site and title; else -- the phone's own row has become S5's since, or its site has moved under it -- by client
     * and title, as the tree itself hides a row behind a listed project of the same client and title. Null when the
     * tree lists no such project.
     */
    fun projectOf(masters: JSONObject?, serverId: String, client: String, site: String, title: String): Project? {
        val all = projects(masters)
        return all.firstOrNull { serverId.isNotBlank() && it.serverId == serverId }
            ?: all.firstOrNull { same(it.client, client) && same(it.site, site) && same(it.title, title) }
            ?: all.firstOrNull { same(it.client, client) && same(it.title, title) }
    }

    /** What Renames.moveShut and Renames.moveRoute ask about ONE project as the tree lists it ([moveFacts]). */
    private class MoveFacts(
        val project: String, val held: Renames.Held?, val hasLocalRow: Boolean,
        val mastersOnly: Boolean, val onWay: Boolean, val demo: Boolean,
    )

    /** Whether the masters hold [projectId] as an entry an ERP bootstrap brought -- not one a read of S5's list added. */
    private fun bootstrapEntry(masters: JSONObject?, projectId: String): Boolean {
        val arr = masters?.optJSONArray("projects") ?: return false
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("project") == projectId) return !o.optBoolean(S5Masters.FROM_S5)
        }
        return false
    }

    /**
     * WHAT :pano's MOVE RULE IS ASKED WITH, gathered in one place for the project [p] as the tree lists it:
     *  - AN ENTRY OF THE MASTERS (the tree's project carries a server id): S5's name for that id ([S5Sites.held]), and
     *    whether it is a bootstrap's entry that S5 does not list (`mastersOnly`);
     *  - THE PHONE'S OWN ROW: the S5 project it is, where S5's list has named one -- by the project id a capture of the
     *    row carries (a capture's site read where its key was minted from, [localSiteFor]; never the demo's), else by
     *    the key this phone remembers for the row ([keyOfRow]). That is the row S5 holds while the masters do not list it
     *    (signed out; or a phone with a live pair, whose bootstrap replaces the masters). And `onWay`: a capture of the
     *    row carries a phone-minted key that S5's list has NOT named here -- gone up since the list was last read, or
     *    about to.
     */
    private fun moveFacts(masters: JSONObject?, captures: List<CaptureStore.Capture>, p: Project): MoveFacts {
        val demo = TourDemo.isDemoProject(p.client, p.title)
        val hasRow = hasLocal("project", p.client, p.site, p.title)
        if (!p.local && p.serverId.isNotBlank()) {
            val held = S5Sites.held(appContext, p.serverId)
            return MoveFacts(p.serverId, held, hasRow,
                mastersOnly = held == null && bootstrapEntry(masters, p.serverId), onWay = false, demo = demo)
        }
        val carried = captures.firstOrNull { c ->
            c.project.isNotBlank() && !TourDemo.isDemoProject(c.customerName, c.projectTitle) &&
                same(c.customerName, p.client) && same(c.projectTitle, p.title) &&
                same(localSiteFor(c.customerName, c.projectTitle), p.site)
        }?.project.orEmpty()
        // the key this phone REMEMBERS for the row, never one worked out from names a move has since changed
        val id = carried.ifEmpty { keyOfRow(S5Keys.learn(appContext, captures), p.client, p.site, p.title) }
        val held = S5Sites.held(appContext, id)
        return MoveFacts(if (held != null) id else "", held, hasRow, mastersOnly = false,
            onWay = held == null && Renames.minted(carried), demo = demo)
    }

    /** Why [p]'s site cannot be changed from this phone at all, or null when it can: Renames.moveShut, asked when the project's dialog opens. */
    fun moveShut(tx: Tx, masters: JSONObject?, captures: List<CaptureStore.Capture>, p: Project, erpLive: Boolean): String? {
        val f = moveFacts(masters, captures, p)
        return Renames.moveShut(tx, f.project, f.held, f.hasLocalRow, f.mastersOnly, erpLive, f.demo)
    }

    /** Where a move of [p] to the site [to] goes: Renames.moveRoute on [moveFacts]. The one caller of the rule. */
    fun moveRoute(
        tx: Tx, masters: JSONObject?, captures: List<CaptureStore.Capture>, p: Project, to: String,
        signedIn: Boolean, erpLive: Boolean, listRead: Boolean = false,
    ): RenameRoute {
        val f = moveFacts(masters, captures, p)
        // ANOTHER project of this client with this title already stands at the site picked (the review of F4): the
        // move is refused, never a merge of two phone-made rows and never two listed projects of one name at one site.
        val twin = projects(masters).any {
            it.key != p.key && same(it.client, p.client) && same(it.site, to) && same(it.title, p.title)
        }
        return Renames.moveRoute(tx, f.project, f.held, f.hasLocalRow, f.mastersOnly, erpLive, signedIn, f.demo,
            from = p.site, to = to, onWay = f.onWay, listRead = listRead, twin = twin)
    }

    /**
     * MOVE THE PHONE'S OWN ROW OF ONE PROJECT TO ANOTHER SITE: the row of [client], [site] and [project] says [to].
     * A row is words in this phone's preferences, so this works with no signal. Where a row of that client and project
     * already stands at [to], the two are one row and the moved one goes. The moved row takes the type and the address
     * of the site it joins (a row of that client already there), and at a site nobody has named yet it keeps its type
     * and carries NO address: an address is the flat's it was typed for. Returns whether a row was moved; the captures
     * need nothing (a capture carries no site).
     */
    fun moveLocal(client: String, site: String, project: String, to: String): Boolean {
        val n = to.trim()
        if (!Renames.named(n) || same(site, n)) return false
        val have = locals()
        val there = have.firstOrNull { same(it.client, client) && same(it.site, n) }
        val twin = have.any { same(it.client, client) && same(it.site, n) && same(it.project, project) }
        var touched = false
        val out = ArrayList<Local>()
        for (l in have) {
            if (same(l.client, client) && same(l.site, site) && same(l.project, project)) {
                if (!twin && !touched) out.add(l.copy(site = n, siteType = there?.siteType ?: l.siteType, address = there?.address ?: ""))
                touched = true
            } else out.add(l)
        }
        if (touched) writeLocals(out)
        return touched
    }

    /**
     * THE PHONE'S COPY OF A BOOTSTRAP ENTRY TAKES ANOTHER SITE NAME: the `site_name` of the masters entry of
     * [projectId] says [to] -- never an entry a read of S5's list added (that one has no name of its own: its site is
     * S5's, else the phone's own row's). For the one case Renames.moveRoute sends here: a project only an old ERP
     * bootstrap names, kept on a phone with no live pair because a capture of it has not reached a server; its first
     * upload then carries this name to S5 as S5's first value ([siteFor]). The entry's link to the bench's site row
     * stays as it is (SiteRows.listed lists that row under the name its projects are listed under). Returns whether
     * anything changed; the caller saves the masters.
     */
    fun setMastersSite(masters: JSONObject, projectId: String, to: String): Boolean {
        val n = to.trim()
        if (projectId.isBlank() || !Renames.named(n)) return false
        val arr = masters.optJSONArray("projects") ?: return false
        var touched = false
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("project") != projectId || o.optBoolean(S5Masters.FROM_S5)) continue
            if (o.optString("site_name") == n) continue
            o.put("site_name", n)
            touched = true
        }
        return touched
    }

    /**
     * The phone's name for the site of one capture's project, as the tree shows it -- found by the project's S5 id,
     * else by client and title -- for the `site` its upload's record carries (AsIsPath.body; S5 takes it only while
     * it holds none). '' when the phone has no name for it but the bucket's.
     */
    fun siteFor(masters: JSONObject?, projectId: String, client: String, title: String): String {
        val all = projects(masters)
        val p = all.firstOrNull { projectId.isNotBlank() && it.serverId == projectId }
            ?: all.firstOrNull { same(it.client, client) && same(it.title, title) }
        return p?.site?.takeIf { it != NO_SITE } ?: localSiteFor(client, title)
    }

    // ---- one read, many questions ---------------------------------------

    /**
     * The whole tree, computed ONCE.
     *
     * Every one of the functions above re-parses the masters JSON and the
     * locals blob from scratch. A screen that asks for the clients, then each
     * client's sites, then each client's project count, pays for that whole
     * parse once per question — and the tree asks a question per row, on
     * every recomposition. Amit, 2026-08-22: "refresh of data is very slow."
     * That is where the time went.
     *
     * A snapshot answers all of it from maps built in a single pass. It is
     * also the honest shape for Compose: an immutable value that can be
     * remembered, so the screen recomposes when the DATA changed rather than
     * whenever something happened to call a function.
     */
    class Snapshot internal constructor(
        val projects: List<Project>,
        val clients: List<String>,
        private val sites: Map<String, List<Site>>,
        private val bySite: Map<String, List<Project>>,
        private val counts: Map<String, Int>,
    ) {
        fun sitesOf(client: String): List<Site> = sites[k(client)] ?: emptyList()
        fun projectsOf(client: String, site: String): List<Project> =
            bySite[k(client) + "\u0000" + k(site)] ?: emptyList()
        fun projectCount(client: String): Int = counts[k(client)] ?: 0
        /** Every project of one client, at any site (the client pack, DESIGN-imagemeter section 41): the client is
         *  matched by the same key as [projectCount], so the chip's "more than one project" and the pack agree. */
        fun projectsOfClient(client: String): List<Project> = projects.filter { k(it.client) == k(client) }
        fun siteCount(client: String): Int = sitesOf(client).size

        private companion object {
            fun k(s: String) = s.trim().lowercase().replace(Regex("[\\s_]+"), " ")
        }
    }

    fun snapshot(masters: JSONObject?): Snapshot {
        val all = projects(masters)
        val locals = locals()
        val typeOf = locals.associate { key(it.site) to it.siteType }
        val addrOf = locals.associate { key(it.site) to it.address }
        val listed = serverSites(masters, all)
        val erp = listed.rows

        val byClient = LinkedHashMap<String, MutableList<Project>>()
        val bySite = LinkedHashMap<String, MutableList<Project>>()
        for (p in all) {
            byClient.getOrPut(key(p.client)) { mutableListOf() }.add(p)
            bySite.getOrPut(key(p.client) + "\u0000" + key(p.site)) { mutableListOf() }.add(p)
        }
        // A CLIENT WITH NO PROJECTS IS STILL A CLIENT, and this list was built
        // from projects alone. Delete a client's last project and the client
        // itself left the tree, taking any sites under it — which is how
        // MEST-SITE-0002 became unreachable on 2026-08-26. The office's own
        // customer name is carried on each site row, so nothing needs
        // inventing; it simply was not read.
        val ownerOf = LinkedHashMap<String, String>()
        for (ek in erp.keys) {
            // the client the row is LISTED under (serverSites): its project's client as the tree names it, else its own
            val owner = listed.owners[ek].orEmpty()
            if (owner.isNotBlank()) {
                ownerOf[ek] = owner
                byClient.getOrPut(key(owner)) { mutableListOf() }
            }
        }

        val sites = LinkedHashMap<String, List<Site>>()
        for ((ck, ps) in byClient) {
            val grouped = LinkedHashMap<String, MutableList<Project>>()
            for (p in ps) grouped.getOrPut(key(p.site)) { mutableListOf() }.add(p)
            // …and the same for its sites: an empty group is a site the office
            // knows about that simply has no jobs on it yet, or any more.
            for ((ek, owner) in ownerOf) {
                if (key(owner) != ck) continue
                // under the name it is LISTED under (SiteRows.listed): its own, or S5's where S5 renamed the site
                val n = listed.names[ek].orEmpty()
                if (n.isNotEmpty()) grouped.getOrPut(key(n)) { mutableListOf() }
            }
            sites[ck] = grouped.map { (sk, sps) ->
                // Same client-scoped lookup as sitesOf. This is the path the
                // TREE actually renders, so a divergence between the two would
                // show one docname on screen and send another over the wire.
                // The client's display name comes from a project when there
                // is one and from the office's own record when there is not.
                val who = sps.firstOrNull()?.client
                    ?: ownerOf.entries.firstOrNull { key(it.value) == ck }?.value ?: ck
                val ek = siteKey(who, sps.firstOrNull()?.site ?: sk)
                Site(
                    client = who,
                    name = sps.firstOrNull()?.site
                        ?: listed.names[ek].orEmpty().ifEmpty { sk },
                    serverId = erp[ek]?.optString("name").orEmpty()
                        .ifEmpty { sps.firstOrNull { it.siteId.isNotBlank() }?.siteId ?: "" },
                    type = erp[ek]?.optString("site_type").orEmpty().ifEmpty { typeOf[sk] ?: "" },
                    city = erp[ek]?.optString("city").orEmpty(),
                    address = erp[ek]?.optString("site_address").orEmpty()
                        .ifEmpty { addrOf[sk] ?: "" },
                    // Same pessimism as sitesOf: a folder that says synced
                    // while one project inside it never left the phone is the
                    // lie that loses a capture.
                    local = sps.any { it.local },
                    serverKnown = erp.containsKey(ek))
            }.sortedWith(compareBy({ siteOrder(it.name) }, { it.name.lowercase() }))
        }

        return Snapshot(
            projects = all,
            clients = (all.map { it.client } + ownerOf.values)
                .distinctBy { it.lowercase() }.sorted(),
            sites = sites,
            bySite = bySite,
            counts = byClient.mapValues { (_, v) -> v.size },
        )
    }

    /** The room master, with a usable fallback: a phone that has never been
     *  online still has to be able to file a capture somewhere sensible. */
    fun rooms(masters: JSONObject?): List<String> {
        val arr = masters?.optJSONArray("rooms")
        if (arr != null && arr.length() > 0) {
            return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }
        return FALLBACK_ROOMS
    }

    // ---- stages ----------------------------------------------------------

    /** The work-stage master, in trade order. Nothing on the phone PICKS one
     *  any more (v61c: a capture is filed by WORK, and the last stage pickers
     *  -- the capture sheet's FILED AT and the photo's STG row -- went with
     *  port 61c slice FW2, with the job-type narrowing that fed them); what
     *  stays reads the thirty-nine as the ERP leg's vocabulary: [phaseOfStage]
     *  and [isWorkStage], for the stage a capture from an older build still
     *  carries. */
    fun stages(masters: JSONObject?): List<Stage> {
        val arr = masters?.optJSONArray("stages") ?: return emptyList()
        val out = mutableListOf<Stage>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(Stage(o.optString("stage"), o.optString("phase"),
                o.optInt("sequence"), splitJobs(o.optString("job_types"))))
        }
        return out.sortedBy { it.sequence }
    }

    /** The phase a work stage belongs to, or "" when the word is not one of
     *  the thirty-nine — which is exactly what a capture taken before the
     *  master existed carries, and why this returns blank rather than
     *  throwing. Its caller falls back to the stored word. */
    fun phaseOfStage(masters: JSONObject?, stage: String): String {
        if (stage.isBlank()) return ""
        return stages(masters).firstOrNull { it.name.equals(stage, true) }?.phase ?: ""
    }

    /** True when this word IS one of the thirty-nine, so it can be sent as
     *  work_stage rather than as a bare phase. */
    fun isWorkStage(masters: JSONObject?, stage: String): Boolean =
        stage.isNotBlank() && stages(masters).any { it.name.equals(stage, true) }

    /** The SKUs a capture on this project may be tagged to. They ride
     *  bootstrap so a technician in a basement can still tag a photo. */
    /**
     * Every SKU on a project — ERP's, plus any an older build recorded here.
     *
     * The phone no longer records SKUs (Amit, 15 Oct 2026: "Remove both").
     * The local half carries only SKUs a phone typed before that update and
     * SyncWorker has not yet uploaded, so a photo can still be tagged to one
     * until it lands; once the bench has it, its row wins below and the local
     * one is forgotten.
     *
     * Takes the whole Project rather than its server id, because a project
     * that has not synced HAS no server id — and that is exactly the case
     * where every SKU on it is local.
     */
    fun skusOf(masters: JSONObject?, project: Project?): List<Sku> {
        if (project == null) return emptyList()
        val erp = mutableListOf<Sku>()
        val arr = masters?.optJSONArray("projects")
        if (arr != null && project.serverId.isNotBlank()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("project") != project.serverId) continue
                val skus = o.optJSONArray("skus") ?: break
                for (j in 0 until skus.length()) {
                    val s = skus.optJSONObject(j) ?: continue
                    erp.add(Sku(s.optString("name"), s.optString("code"),
                        s.optString("room"), s.optString("article")))
                }
                break
            }
        }
        // A local row loses to an ERP one for the same article in the same
        // room: once the bench has it, the bench's code is the real one.
        val taken = erp.map { key(it.room) + "\u0000" + key(it.article) }.toSet()
        val locals = localSkusOf(project.title).filterNot {
            key(it.room) + "\u0000" + key(it.articleName) in taken
        }.map {
            Sku(name = "", code = previewCode(project.client, it.room, it.articleCode),
                room = it.room, article = it.articleName)
        }
        return erp + locals
    }

    /** [rows]: ERP's site rows by client and the name each is LISTED under; [names]: that name, and [owners]: that client, by the same key. */
    private class ServerSites(val rows: Map<String, JSONObject>, val names: Map<String, String>,
                              val owners: Map<String, String> = emptyMap())

    /** ERP's own site rows, keyed the same way site names are matched.
     *
     *  Without this the type and address were read from the OFFLINE list
     *  only, so a site the office created — the common case — showed neither,
     *  and typing them on the phone looked like it had not saved. */
    /** ERP's own sites, keyed by CLIENT AND NAME.
     *
     *  Keyed by name alone this map silently dropped sites: four customers on
     *  this bench have a site called "Main site", and each overwrote the last,
     *  so five of them shared one entry. Every field read through it — type,
     *  city, address, and now the docname a delete is aimed at — would have
     *  been some other customer's. A site row carrying the wrong docname is
     *  the worst bug this app could have, because the delete would succeed.
     */
    /**
     * THE NAME A ROW IS LISTED UNDER IS :pano's RULE (SiteRows.listed, port 62 slice A2; the plan critic's finding 2).
     * The masters' `sites` array is kept as an ERP bootstrap brought it, so after S5 took a site's new name the row of
     * the OLD name would be listed beside it as an empty site. A row whose docname is the `site` of a project that S5
     * names differently is therefore keyed -- and listed -- under S5's name: the same site as its projects. A row
     * under its OWN name goes in first, so a row S5's name moved never takes the place of the row that is called that.
     * [projects] are the projects as the tree lists them (their `site` already S5's where S5 holds one).
     */
    private fun serverSites(masters: JSONObject?, projects: List<Project>): ServerSites {
        val arr = masters?.optJSONArray("sites") ?: return ServerSites(emptyMap(), emptyMap())
        val objs = ArrayList<JSONObject>()
        val rows = ArrayList<SiteRows.Row>()
        // A ROW IS ITS PROJECT'S CLIENT'S (port 63 slice 5): the row carries the bench's own customer name, and a
        // project that links to it may be listed under the name S5 holds for its client. Keyed under its own owner
        // then, the row stood beside its projects as an empty site of a client that is no longer listed.
        val linked = projects.filter { it.siteId.isNotBlank() }.associate { it.siteId to it.client }
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val n = o.optString("site_name").trim()
            if (n.isEmpty()) continue
            val owner = ClientNames.nameOf(linked[o.optString("name")],
                o.optString("customer_name").ifBlank { o.optString("customer") })
            objs.add(o)
            rows.add(SiteRows.Row(o.optString("name"), owner, n))
        }
        val under = SiteRows.listed(rows, projects.map { SiteRows.Proj(it.client, it.site, it.siteId) })
        val out = LinkedHashMap<String, JSONObject>()
        val names = LinkedHashMap<String, String>()
        val owners = LinkedHashMap<String, String>()
        for (own in listOf(true, false)) {
            for (i in rows.indices) {
                if ((key(under[i]) == key(rows[i].name)) != own) continue
                val k = siteKey(rows[i].client, under[i])
                if (!own && out.containsKey(k)) continue
                out[k] = objs[i]
                names[k] = under[i]
                owners[k] = rows[i].client
            }
        }
        return ServerSites(out, names, owners)
    }

    /** The one key shape for an ERP site: whose it is, then what it is called. */
    private fun siteKey(client: String, site: String) = key(client) + "\u0000" + key(site)

    /** The Site Type options the SERVER offers. Never a list held here: a
     *  type added to the doctype and not to the app is one nobody can pick. */
    fun siteTypes(masters: JSONObject?): List<String> {
        val arr = masters?.optJSONArray("site_types") ?: return DEFAULT_SITE_TYPES
        val out = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        return out.ifEmpty { DEFAULT_SITE_TYPES }
    }

    fun jobTypes(masters: JSONObject?): List<String> {
        val arr = masters?.optJSONArray("job_types") ?: return listOf(JOB_NEW, JOB_REPAIR, JOB_INSTALL)
        val out = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        return out.ifEmpty { listOf(JOB_NEW, JOB_REPAIR, JOB_INSTALL) }
    }

    // ---- naming ----------------------------------------------------------

    private fun key(s: String) = s.trim().lowercase().replace(Regex("[\\s_]+"), " ")
    private fun same(a: String, b: String) = key(a) == key(b)
    /** '(no site)' sorts last: it is a bucket, not a place, and a real site
     *  should never be pushed below it. */
    private fun siteOrder(name: String) = if (name == NO_SITE) 1 else 0

    private fun splitJobs(raw: String) =
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        // Stored values, the wire (port 61c slice M2): shown through Masters.site_name, which
        // carries common.main_site and app.no_site — "Main site" reads मुख्य साइट, "(no site)" (साइट नाही).
        const val DEFAULT_SITE = "Main site" // text:value a stored site name, shown through Masters.site_name

        /** Only a fallback for a phone that has never synced. The live list
         *  comes from the server (masters.site_types) so the doctype stays the
         *  one place a type is added or retired. Shown through Masters.site. */
        val DEFAULT_SITE_TYPES = listOf(
            "Flat", "Bungalow", "Row House", "Office", "Shop", "Other") // text:value stored site types, shown through Masters.site
        const val NO_SITE = "(no site)" // text:value a stored site name, shown through Masters.site_name
        const val JOB_NEW = "New work" // text:value a stored job type, shown through Masters.job
        const val JOB_REPAIR = "Repair" // text:value a stored job type, shown through Masters.job
        const val JOB_INSTALL = "Supply & install" // text:value a stored job type, shown through Masters.job
        const val BASIS_NOS = "Nos" // text:value the SKU basis, the wire ("Nos" stays Latin on the served page)

        /** The month names through the card's own keys, date.month.1–12 (port 61c slice M2, the M2
         *  critic's second round): the card keys them with MR deliberately Latin, so "4 Jan" reads
         *  the same under मराठी TODAY — but the words live once, in the keys, not in a second list
         *  here that an MR edit to date.month.* would silently leave behind. */
        private fun month(tx: Tx, m: Int): String = when (m) {
            1 -> tx.date_month_1; 2 -> tx.date_month_2; 3 -> tx.date_month_3
            4 -> tx.date_month_4; 5 -> tx.date_month_5; 6 -> tx.date_month_6
            7 -> tx.date_month_7; 8 -> tx.date_month_8; 9 -> tx.date_month_9
            10 -> tx.date_month_10; 11 -> tx.date_month_11; else -> tx.date_month_12
        }

        /** "2026-08-12" → "12 Aug". ISO dates are for machines; a date on a
         *  phone row is read at a glance and the year is almost always this
         *  one. Anything that is not an ISO date is passed through untouched
         *  rather than mangled. */
        fun day(tx: Tx, iso: String): String {
            val p = iso.split("-")
            if (p.size != 3) return iso
            val m = p[1].toIntOrNull() ?: return iso
            val d = p[2].toIntOrNull() ?: return iso
            if (m !in 1..12) return iso
            return "$d " + month(tx, m)
        }

        fun keyOf(client: String, site: String, project: String) =
            listOf(client, site, project)
                .joinToString("|") { it.trim().lowercase().replace(Regex("[\\s_]+"), " ") }

        /** Only used before the phone has ever reached ERP — and it must be
         *  the SAME vocabulary the bench uses, which it was not.
         *
         *  This list carried "Dining", "Pooja" and "Toilet" while the master
         *  had "Dining Room", "Pooja Room" and "Bathroom". A phone that had
         *  never been online therefore filed captures against three rooms
         *  ERPNext has never heard of, and nothing said so: the capture
         *  synced, the room string simply did not match a master row. Two
         *  lists of the same thing in two languages drift exactly this way,
         *  which is why this one is now copied from install.DEFAULT_ROOMS
         *  rather than written out afresh.
         *
         *  Kept in the master's order so a diff between the two reads. */
        val FALLBACK_ROOMS = listOf(
            "Master Bedroom", "Kids Bedroom", "Guest Bedroom", "Bedroom 4", // text:value the bench's room master, shown through Masters.room
            "Bedroom 5", "Bathroom", "Toilet 1", "Toilet 2", "Toilet 3", // text:value the bench's room master, shown through Masters.room
            "Toilet 4", "Toilet 5", "Living Room", "Dining Room", "Family Lounge", // text:value the bench's room master, shown through Masters.room
            "Home Theatre", "Kitchen", "Study", "Utility", "Store", "Servant Room", // text:value the bench's room master, shown through Masters.room
            "Foyer", "Passage", "Staircase", "Balcony", "Dry Balcony", "Terrace", "Car Porch", // text:value the bench's room master, shown through Masters.room
            "Garden", "Pooja Room", "Other", // text:value the bench's room master, shown through Masters.room
        )
    }
}

/** Whether the project [title] of [client] lists this capture (TreeKeep.lists): every list, count, tile, export and pack of a project's rooms asks this. */
internal fun CaptureStore.Capture.isIn(client: String, title: String): Boolean =
    TreeKeep.lists(client, title, customerName, projectTitle, byClient = BuildConfig.PUBLIC_SIGNIN)

/** The same of [project], as the tree lists it; null: none is open. */
internal fun CaptureStore.Capture.isIn(project: Catalogue.Project?): Boolean = isIn(project?.client.orEmpty(), project?.title.orEmpty())
