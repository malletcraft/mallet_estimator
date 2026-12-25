package com.malletcrafts.interiorestimate

import android.content.Context
import android.util.Log
import com.malletcrafts.interiorestimate.pano.Album
import com.malletcrafts.interiorestimate.pano.ClientNames
import com.malletcrafts.interiorestimate.pano.Deletes
import com.malletcrafts.interiorestimate.pano.KeyBook
import com.malletcrafts.interiorestimate.pano.Renames
import com.malletcrafts.interiorestimate.pano.TreeKeep
import com.malletcrafts.interiorestimate.pano.UploadNote
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * THE PHONE SIGNS IN TO S5, NOT TO ERP (migration slices A+C pulled forward; Amit,
 * 22 Oct 2026: "remove the erp key pair dependency and let S5 be store for apk").
 *
 * The person types their ERP email and password once. S5 (MCFT Interior Estimate's web
 * half) checks them against ERP, ends that ERP session, and hands back its OWN session --
 * the cookie mie_s, 12 hours -- which every /api/asis* route accepts in place of the ERP
 * key. So no API key and secret have to be generated on a User page and typed into a
 * phone any more.
 *
 * The password is KEPT so an expired session renews itself (relogin) instead of failing
 * an upload: a survey is taken on site and uploaded whenever there is signal, often after
 * the 12 hours are gone. Stored in plain app-private preferences for the same reason
 * FrappeClient.save gives -- the process is the trust boundary on a work-profile phone,
 * and half-configured encrypted prefs fail at first sync in a way plain prefs never do.
 *
 * DURING THE MIGRATION the ERP legs stay working for a phone that still holds a pair
 * (slices B and D still feed off bootstrap), and when both exist the S5 session wins
 * (S5Auth.current). Nothing here ever touches the capture queue.
 */
object S5Session {

    private const val TAG = "S5Session"
    private const val PREFS = "s5_session"
    /** Renewed an hour before S5's 12 h end, so a sync never sends a session about to lapse. */
    private const val FRESH_MS = 11L * 60 * 60 * 1000
    /** S5's own session lifetime (SESSION_TTL in asis.js). */
    private const val TTL_MS = 12L * 60 * 60 * 1000

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun url(path: String) = BuildConfig.WEB_URL.trimEnd('/') + path

    /** Whether this phone holds an S5 sign-in (email and password), whatever the cookie's age. */
    fun signedIn(context: Context): Boolean {
        val p = prefs(context)
        return !p.getString("usr", null).isNullOrBlank() && !p.getString("pwd", null).isNullOrBlank()
    }

    /** Who S5 says this is -- {user, full_name, kind, suppliers, customers} -- or null when signed out. */
    fun who(context: Context): JSONObject? =
        prefs(context).getString("who", null)?.let { runCatching { JSONObject(it) }.getOrNull() }

    /** The session as the Cookie header value, or null when there is none. Never log it. */
    fun cookieAuth(context: Context): String? =
        prefs(context).getString("cookie", null)?.takeIf { it.isNotBlank() }?.let { "mie_s=$it" }

    /** Sign-in writes and sign-out are serialised on this, so a background renewal cannot write
     *  a session back after the person signed out (review, 22 Oct 2026). */
    private val lock = Any()

    /** Bumped by every sign-out; a sign-in started before it writes nothing. */
    private fun epochOf(context: Context) = prefs(context).getLong("epoch", 0L)

    /** The sign-out epoch now: an album drain pins its pass to it (AlbumOutbox, port 61c slice K4). */
    fun epoch(context: Context): Long = synchronized(lock) { epochOf(context) }

    /** whoami's user as S5 matches a party (Album.partyKey), '' when nobody is named: the login an album outbox is keyed by. */
    fun loginKey(context: Context): String = Album.partyKey(who(context)?.optString("user"))

    /**
     * The live session cookie ONLY while the S5 sign-in is still [login]'s, since the sign-out [epoch] it was read at
     * (port 61c slice K4, the K4 critic, finding 8): an album op is sent under the login it was queued under, never the
     * next person's and never the legacy ERP key. Null otherwise, or when no live session is held. Never log it.
     */
    fun cookieFor(context: Context, login: String, epoch: Long): String? = synchronized(lock) {
        if (epochOf(context) != epoch || !signedIn(context) || login.isBlank() || loginKey(context) != login) null
        else liveCookie(context)
    }

    /** One sign-in's outcome: [error] null when signed in. [refused] = ERP or S5 said no to THESE
     *  credentials (wrong password, account not linked, not staff) -- trying them again cannot
     *  help and only counts failed logins against the person's ERP account. */
    private class Outcome(val error: String?, val refused: Boolean)

    /**
     * Sign in with ERP's email and password. BLOCKING -- call it off the main thread.
     * Returns null on success, else one short line for the person: S5's own error text
     * when it gave one (wrong password, account not linked, ERP unreachable), or
     * "web unreachable" when there was no answer at all.
     */
    fun login(context: Context, usr: String, pwd: String): String? =
        attempt(context, usr, pwd, synchronized(lock) { epochOf(context) }).error

    // The error strings are UploadNote's constants (port 61c slice M6): they are STORED — relogin
    // writes one into prefs (`refused`), AsIsUpload folds it into a capture's note — so they live
    // with the stored notes' ONE mapper, UploadNote.line, which draws them in the live language.
    // S5's OWN error sentence (its /api/auth/login body's text) still travels as given: data.
    private fun attempt(context: Context, usr: String, pwd: String, epoch: Long): Outcome {
        val u = usr.trim()
        if (u.isBlank() || pwd.isBlank()) return Outcome(UploadNote.EMAIL_PASSWORD_NEEDED, false)
        val body = JSONObject().put("usr", u).put("pwd", pwd).toString().toByteArray(Charsets.UTF_8)
        val a = try {
            AsIsUpload.exchange("POST", url("/api/auth/login"), "", body, "application/json; charset=utf-8")
        } catch (e: Exception) {
            // IOException above all (no signal, DNS, TLS); never the request, which carries the password.
            return Outcome(UploadNote.WEB_UNREACHABLE, false)
        }
        if (!a.ok) {
            val text = runCatching { JSONObject(a.body).optString("error") }.getOrNull().orEmpty()
                .replace(Regex("\\s+"), " ").trim().take(160)
            val msg = when {
                a.code == 401 -> text.ifBlank { UploadNote.ERP_NOT_ACCEPT }
                text.isNotBlank() -> text
                else -> UploadNote.WEB_ANSWERED_PREFIX + a.code
            }
            // S5 answers 401 for a refused email/password and 403 for an account linked to nobody.
            return Outcome(msg, a.code == 401 || a.code == 403)
        }
        val cookie = a.setCookie?.let { COOKIE.find(it)?.groupValues?.get(1) }
            ?: return Outcome(UploadNote.WEB_NO_SESSION, false)
        val who = runCatching { JSONObject(a.body) }.getOrNull() ?: JSONObject()
        who.remove("ok")
        // STAFF ONLY. S5 signs in vendors and clients too, but every write this phone makes
        // (room, photos, readings, wish list) is staff-gated there, so a vendor's session would
        // look configured and have every capture refused. The session S5 just made is ended.
        val kind = who.optString("kind")
        if (kind != "staff") {
            runCatching { AsIsUpload.exchange("POST", url("/api/auth/logout"), "mie_s=$cookie", null, null) }
            return Outcome(UploadNote.onlyStaff(kind), true)
        }
        synchronized(lock) {
            if (epochOf(context) != epoch) return Outcome(UploadNote.SIGNED_OUT_MEANWHILE, false)
            prefs(context).edit()
                .putString("usr", u)
                .putString("pwd", pwd)
                .putString("cookie", cookie)
                .putString("who", who.toString())
                .putLong("cookie_at", System.currentTimeMillis())
                .remove("refused")
                .apply()
        }
        return Outcome(null, false)
    }

    /**
     * Sign in again with the stored email and password. Blocking. Whether it worked.
     *
     * A REFUSAL SIGNS THE PHONE OUT OF S5 (review, 22 Oct 2026): the password and session are
     * dropped -- the email is kept to prefill the sign-in -- so [signedIn] turns false, nothing
     * posts that password to ERP again (Frappe locks an account after repeated failed logins),
     * and the app asks the person to sign in, saying why ([refusal]). A network failure keeps
     * everything: it says nothing about the password.
     */
    fun relogin(context: Context, asLogin: String? = null, atEpoch: Long? = null): Boolean {
        // An album drain's renewal names the login and epoch its pass started under (port 61c slice K4): another
        // person signed in meanwhile is never renewed for it, nor their password posted for the first person's op.
        val (u, w, e) = synchronized(lock) {
            val p = prefs(context)
            if (atEpoch != null && epochOf(context) != atEpoch) return false
            if (asLogin != null && loginKey(context) != asLogin) return false
            Triple(p.getString("usr", null), p.getString("pwd", null), epochOf(context))
        }
        if (u.isNullOrBlank() || w.isNullOrBlank()) return false
        val out = attempt(context, u, w, e)
        // The reason only, never the credentials.
        if (out.error != null) Log.w(TAG, "S5 sign-in not renewed: ${out.error}")
        if (out.error != null && out.refused) synchronized(lock) {
            if (epochOf(context) == e) prefs(context).edit()
                .remove("pwd").remove("cookie").remove("cookie_at")
                .putString("refused", out.error)
                .apply()
        }
        return out.error == null
    }

    /** Why the last renewal was refused and the phone signed out of S5, or null. */
    fun refusal(context: Context): String? =
        prefs(context).getString("refused", null)?.takeIf { it.isNotBlank() }

    /** Renew the session when it is missing or older than 11 hours. Blocking. Whether a usable session is held. */
    fun ensureFresh(context: Context): Boolean {
        if (!signedIn(context)) return false
        val p = prefs(context)
        val at = p.getLong("cookie_at", 0L)
        val stale = cookieAuth(context) == null || System.currentTimeMillis() - at > FRESH_MS
        return if (stale) relogin(context) else true
    }

    /** The session as the Cookie header ONLY while S5 still honours it (under 12 h old), else
     *  null -- so an expired cookie never hides a legacy pair that still works. Non-blocking. */
    fun liveCookie(context: Context): String? {
        val at = prefs(context).getLong("cookie_at", 0L)
        return cookieAuth(context)?.takeIf { System.currentTimeMillis() - at < TTL_MS }
    }

    /**
     * Sign out: forget the email, password, session and who -- and nothing else. A
     * technician handing the phone on must not take unsent captures with them (the same
     * rule as FrappeClient.forget). S5 is told to end the session on a background thread,
     * best effort: this is called from the UI, and a session S5 is never told about simply
     * lapses after its 12 hours. The projects only S5 listed for this person go too
     * (S5Masters.forget), so the next person does not see them -- and every album mirror
     * (AlbumSync.forgetAll), which is the album as THIS person's role saw it (QV review).
     */
    fun signOut(context: Context) {
        val cookie = synchronized(lock) {
            val c = cookieAuth(context)
            // clear() runs first whatever the order, so the bumped epoch survives it.
            prefs(context).edit().clear().putLong("epoch", epochOf(context) + 1).apply()
            c
        }
        S5Masters.forget(context)
        AlbumSync.forgetAll(context)
        // S5's client names are staff's, read by this login (the review of port 63 slice 5): they go with it, so the
        // next person on this phone -- or nobody -- is shown none of them and backfills none (S5Clients.forgetAll).
        S5Clients.forgetAll(context)
        if (cookie != null) Thread {
            runCatching { AsIsUpload.exchange("POST", url("/api/auth/logout"), cookie, null, null) }
        }.start()
    }

    /**
     * THE PUBLIC COPY HOLDS NO STAFF SIGN-IN (DESIGN-public-signin.md §24, choice 14). The Play copy is installed
     * over the earlier staff builds under the same application id, so an email, a password and a session typed for
     * STAGE -- and a legacy ERP key pair -- would still be on the phone while its server is production. This forgets
     * them before anything reads them: the email, password, session and who, and the key pair with its refusal
     * flag (FrappeClient.forgetKey). NOTHING ELSE goes -- no room, photo, capture or queue, none of the projects,
     * client names and album pictures that signOut drops (a public copy could never read them again), not the
     * Google sign-in -- and NOTHING IS SENT: signOut's logout call would carry a stage session to production.
     * The epoch is bumped as in signOut, so a staff request still in the air writes no session back. Run at every
     * start and every sync of a public copy; it writes only while there is something to forget.
     */
    fun forgetStaff(context: Context) {
        synchronized(lock) {
            val p = prefs(context)
            if (p.all.keys.any { it != "epoch" }) p.edit().clear().putLong("epoch", epochOf(context) + 1).apply()
        }
        FrappeClient.forgetKey(context)
    }

    /**
     * Whether anything of a staff sign-in is on this phone: what [forgetStaff] forgets. A public copy that finds one follows a
     * staff build that ran here signed in, which lists a project under the client S5 names and its rooms by their title alone
     * (RoomsBack.split).
     */
    fun staffHeld(context: Context): Boolean =
        synchronized(lock) { prefs(context).all.keys.any { it != "epoch" } } || FrappeClient.authorization(context) != null

    /** mie_s in a set-cookie line: S5's random id is 64 hex; logout sets it blank, which never matches. */
    private val COOKIE = Regex("(?:^|[\\s,;])mie_s=([0-9a-f]{64})")
}

/** The ONE place a request to S5 picks its credentials. */
object S5Auth {

    /**
     * The S5 session when this phone has a live one, else the legacy ERP key -- the session
     * WINS when both exist (22 Oct 2026), so a phone moved onto S5 is not still acting as the
     * key's owner on the web. A cookie past S5's 12 hours counts as none (S5Session.liveCookie).
     * Null when neither is held. Non-blocking: [fresh] is the one that renews.
     */
    fun current(context: Context): String? =
        S5Session.liveCookie(context) ?: FrappeClient.authorization(context)

    /** [current] after renewing a session near its end (S5Session.ensureFresh). BLOCKING --
     *  for the calls that run off the main thread anyway (the project list, quote stage, wish
     *  list, readings), so a screen opened after 12 h offline does not meet a 401. */
    fun fresh(context: Context): String? {
        if (S5Session.signedIn(context)) S5Session.ensureFresh(context)
        return current(context)
    }

    /** Whether [project] is a phone-minted key ([localKey]) rather than an ERP Project id. */
    fun isLocalKey(project: String) = project.startsWith("S5-")

    /**
     * The S5 project for a capture of a site with no project id yet, when there is no ERP leg
     * to mint one: a project the masters already hold for this client and title (normalised
     * as Catalogue does, at any site -- as ERP's ensureSite matched); else THE KEY THIS PHONE
     * REMEMBERS for that client and title (S5Keys); and only where it remembers none, a key
     * minted now ([localKey]) -- and remembered from this moment.
     *
     * REMEMBERED, NEVER RE-DERIVED (the review of F4, 23 Nov 2026; DESIGN-tree.md §10). The
     * minted key is a hash of client|site|title, and it used to be worked out again here every
     * time: after a project was moved to another site, or its site renamed, the names gave a
     * DIFFERENT key, so once the project's captures had left the phone (S5 then lists it with no
     * client, and the masters no longer tie it to one) the next capture made a second S5 project.
     * The book is read with every capture on this phone taken into it first, so a key minted by a
     * build before the book existed is found too.
     */
    fun keyFor(context: Context, client: String, title: String): String {
        val want = Catalogue.keyOf(client, "", title)
        val store = CaptureStore(context)
        val ps = store.masters()?.optJSONArray("projects")
        if (ps != null) for (i in 0 until ps.length()) {
            val p = ps.optJSONObject(i) ?: continue
            val id = p.optString("project")
            if (id.isBlank()) continue
            // the client as the tree lists the project: S5's name for it first (port 63 slice 5; ClientNames.nameOf)
            val c = ClientNames.nameOf(S5Clients.held(context, id)?.site,
                p.optString("customer_name").ifBlank { p.optString("customer") })
            if (Catalogue.keyOf(c, "", p.optString("title")) == want) return id
        }
        KeyBook.keyFor(S5Keys.learn(context, store.all()), client, title)?.let { return it }
        val minted = localKey(client, Catalogue(context).localSiteFor(client, title), title)
        S5Keys.remember(context, minted, client, title)
        return minted
    }

    /**
     * The S5 project key for a site that exists ONLY on this phone (no ERP leg to mint a
     * Project id): "S5-" + the first 10 hex of SHA-256 of client|site|title, normalised
     * exactly as Catalogue.keyOf (trimmed, lower case, runs of space and underscore as one
     * space). DETERMINISTIC on purpose, so two captures of one new site -- or a capture made
     * after the app was reinstalled -- share one S5 project rather than forking it.
     */
    fun localKey(client: String, site: String, title: String): String {
        val src = Catalogue.keyOf(client, site, title)
        val d = MessageDigest.getInstance("SHA-256").digest(src.toByteArray(Charsets.UTF_8))
        return "S5-" + d.joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }.take(10)
    }
}

/** The project list from S5, in the masters shape the tree reads (Catalogue.erpProjects). */
object S5Masters {

    private const val TAG = "S5Masters"

    /**
     * GET /api/asis, folded into the masters this phone already holds. Blocking. Null on
     * ANY failure -- never throws -- so the stale masters are kept rather than emptied.
     *
     * MERGED, NOT REPLACED: the masters also carry the room, stage, site and job-type lists
     * a bootstrap brought, which S5 does not serve; replacing the file would empty every
     * picker. With a live ERP pair only "projects" changes: an entry this phone already had (an
     * ERP bootstrap's, with its site and stage) is kept as it is, and a project only S5 knows is
     * added. Without one the bootstrap's projects and site rows are first cut to what S5 lists
     * (below).
     *
     * S5's `customer` is an ERP Customer id and stays exactly that -- it is what S5's
     * maySee compares and what the upload sends back -- while `customer_name`, which the
     * tree files a project under, falls back to the name typed on this phone's own captures
     * of that project when S5 has no customer (a site that exists only on phones).
     *
     * THE SITE NAME IS S5'S (port 62 slice A2, 11 Nov 2026; Amit: "Yes — S5 keeps the site name").
     * Each row of the list carries the project's `site` and `site_at` since S5's slice A1, and
     * they go to S5Sites -- one home for S5's names, kept by S5's own stamp, which the tree reads
     * first for whichever masters entry holds the project (a bootstrap's or an S5 one). An S5
     * entry is no longer stamped with the name of this phone's own row (audit R4: that copy was
     * what the tree showed, and a rename did not update it); where S5 holds no name yet the tree
     * resolves it from that row itself (Catalogue.erpProjects).
     *
     * WITH NO LIVE ERP PAIR, S5'S LIST IS THE LIST (port 63 slice F4a, 23 Nov 2026; Amit, with build
     * 0.3.350 on his phone: "get rid of any other clients"). "Bootstrap entries stay" was right while
     * a bootstrap was replaced by the next one. On a phone whose pair is gone or refused there is no
     * next one, so the clients, sites and projects of the day its key died stayed listed for ever,
     * whatever was cancelled or deleted in ERP since: every read here kept them, and sign-out drops
     * only the entries S5 added. So [erpLive] is asked of the caller, and without it each bootstrap
     * project and each row of the bootstrap's `sites` stays only where :pano's rule keeps it
     * (TreeKeep.keepsProject, TreeKeep.keepsSite: S5 lists the project, or a capture of it has not
     * reached a server yet; a site row while a kept project links to it). The rooms, job types, site
     * types and stages are still merged, not replaced, and the rows made on this phone (Catalogue's
     * local rows) are not touched.
     *
     * @param erpLive whether this phone holds a live ERP pair ([erpLive]): false in the sync's S5 leg,
     *                which runs only with no pair or a refused one
     */
    fun fetch(context: Context, erpLive: Boolean): JSONObject? = try {
        val auth = S5Auth.fresh(context) ?: throw IllegalStateException("not signed in")
        val o = JSONObject(AsIsUpload.send("GET", BuildConfig.WEB_URL.trimEnd('/') + "/api/asis", auth, null, null))
        // A 200 without the list is not "no projects": it would hide every one.
        val arr = o.getJSONArray("projects")
        S5Sites.takeRead(context, (0 until arr.length()).mapNotNull { i -> Renames.listedOf(JsonRead, arr.opt(i)) })
        // S5's CLIENT NAME for each project rides the same list, for staff (port 63 slice 5): kept in S5Clients, which
        // the tree reads first and where this phone's own rows of the project follow the name. Before the captures
        // are read below, so the entries built here already carry it.
        S5Clients.takeRead(context, (0 until arr.length()).mapNotNull { i -> ClientNames.listedOf(JsonRead, arr.opt(i)) }, listed = arr.length())
        val store = CaptureStore(context)
        val captures = store.all()
        // The keys this phone remembers, with every capture's own taken in first (S5Keys): the client and title of a
        // project S5 lists with no customer once no capture of it is left here (below).
        val book = S5Keys.learn(context, captures)
        val base = store.masters()?.let { JSONObject(it.toString()) } ?: JSONObject()
        val had = base.optJSONArray("projects") ?: JSONArray()
        val known = mutableSetOf<String>()
        val out = JSONArray()
        // What TreeKeep asks: the ids S5 just listed, and every capture on this phone with whether a server holds it.
        val listed = HashSet<String>()
        for (i in 0 until arr.length()) {
            val id = arr.optJSONObject(i)?.optString("project").orEmpty()
            if (id.isNotBlank()) listed.add(id)
        }
        val caps = captures.map { TreeKeep.Cap(it.project, it.customerName, it.projectTitle, sent = it.state == "SYNCED") } // text:value the store's state, a wire value
        val keptSites = HashSet<String>()
        for (i in 0 until had.length()) {
            val p = had.optJSONObject(i) ?: continue
            // An entry an earlier S5 read added is REPLACED by this read, so access S5 has since
            // taken away -- or a previous person's list -- does not linger.
            if (p.optBoolean(FROM_S5)) continue
            // A bootstrap entry stays where TreeKeep keeps it: always with a live pair; without one only while S5
            // lists the project or a capture of it exists only on this phone. Client and title as the tree reads them.
            val entry = TreeKeep.Entry(
                project = p.optString("project"),
                client = p.optString("customer_name").ifBlank { p.optString("customer") },
                title = p.optString("title").ifBlank { p.optString("project") },
                siteId = p.optString("site"))
            if (!TreeKeep.keepsProject(entry, erpLive, listed, caps)) continue
            out.put(p)
            known.add(entry.project)
            keptSites.add(entry.siteId)
        }
        // The bootstrap's site rows: a row no kept project links to would list its owner as a client with an empty site.
        base.optJSONArray("sites")?.let { rows ->
            val keep = JSONArray()
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                if (TreeKeep.keepsSite(row.optString("name"), erpLive, keptSites)) keep.put(row)
            }
            base.put("sites", keep)
        }
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val key = p.optString("project")
            if (key.isBlank() || key in known) continue
            val title = p.optString("title")
            val customer = p.optString("customer")
            val mine = captures.firstOrNull { it.project == key }
            // A project S5 holds with no customer and no capture of it on this phone (one made
            // on another phone, or before a reinstall) is filed under a visible bucket: the tree
            // drops a project with no client, and an invisible project is worse than an awkward
            // folder. The phone never sends a typed name as the customer: S5 grants a client
            // account access by that id.
            // ...BUT A PROJECT THIS PHONE ONCE SHOT IS STILL ITS CLIENT'S (the review of F4): the client and title its
            // key was remembered for (S5Keys) stand in where no capture of it is left on the phone. Without them a
            // phone-made project whose photos had been removed here was listed under "(no client)", beside the
            // phone's own row of it under its client -- and its next capture minted a second key.
            val kept = KeyBook.namesOf(book, key)
            val client = customer.ifBlank { mine?.customerName.orEmpty() }.ifBlank { kept?.client.orEmpty() }.ifBlank { NO_CLIENT }
            val t = title.ifBlank { mine?.projectTitle.orEmpty() }.ifBlank { kept?.title.orEmpty() }
            val m = JSONObject()
                .put("project", key)
                .put("title", t)
                .put("customer", customer)
                .put("customer_name", client)
                .put(FROM_S5, true)
            out.put(m)
            known.add(key)
        }
        base.put("projects", out)
        base
    } catch (e: Exception) {
        Log.w(TAG, "projects not read from S5: " + (e.message?.take(160) ?: e.javaClass.simpleName))
        null
    }

    /**
     * Whether this phone holds a LIVE ERP pair -- one is stored and the bench has not refused it (TreeKeep.erpLive):
     * the one place :app reads the two facts, for [fetch] and for the rename and delete routes (Renames.route,
     * Deletes.route). The refusal is the sync's own finding (FrappeClient.setRefused, from its one bootstrap probe).
     */
    fun erpLive(context: Context): Boolean =
        TreeKeep.erpLive(pair = FrappeClient.load(context) != null, refused = FrappeClient.refused(context))

    /**
     * S5'S LIST, READ NOW FOR ONE DELETE (the review of F4, 23 Nov 2026; DESIGN-tree.md §10): how the read came out
     * and every project id it named, as Deletes.route is asked (Deletes.Tie's listRead and freshNames). ONE GET with
     * the S5 SESSION -- never the legacy ERP key, which S5 also takes but which cannot show that its owner is staff:
     * a list read by anyone else is short for another reason and proves nothing (UNPROVEN). The phone's own record
     * of who signed in says staff or not (S5Session.who's `kind`, as S5 answered at sign-in). Blocking; never throws:
     * no session that S5 still honours, no answer, or a 200 without the list is OFFLINE. NOTHING IS WRITTEN HERE --
     * not the masters, not S5's names: what a delete forgets is the delete's own step, for the keys the rule names.
     */
    fun listedNow(context: Context): Pair<Deletes.ListRead, Set<String>> = try {
        if (S5Session.signedIn(context)) S5Session.ensureFresh(context)
        val cookie = S5Session.liveCookie(context)
        if (cookie == null) Pair(Deletes.ListRead.OFFLINE, emptySet<String>())
        else {
            val o = JSONObject(AsIsUpload.send("GET", BuildConfig.WEB_URL.trimEnd('/') + "/api/asis", cookie, null, null))
            // A 200 without the list is not "S5 lists nothing": it would let every row go.
            val arr = o.getJSONArray("projects")
            val named = HashSet<String>()
            for (i in 0 until arr.length()) {
                val id = arr.optJSONObject(i)?.optString("project").orEmpty()
                if (id.isNotBlank()) named.add(id)
            }
            val staff = S5Session.who(context)?.optString("kind") == "staff" // text:value S5's own word for the login's kind, compared
            Pair(if (staff) Deletes.ListRead.READ else Deletes.ListRead.UNPROVEN, named)
        }
    } catch (e: Exception) {
        Log.w(TAG, "projects not read from S5 for a delete: " + (e.message?.take(160) ?: e.javaClass.simpleName)) // text:value log line
        Pair(Deletes.ListRead.OFFLINE, emptySet<String>())
    }

    /**
     * The masters' own half of a delete that proved S5 no longer lists [keys] (DeleteRoute.Gone): every entry a read
     * of S5's list had added for one of them goes -- never a bootstrap's entry, which is the bench's (TreeKeep cuts
     * those at the next read of S5's list on a phone with no live pair). The next read would drop them anyway; done
     * here so the row is gone from the tree the moment the delete says so.
     */
    fun forgetKeys(context: Context, keys: List<String>) {
        if (keys.isEmpty()) return
        runCatching {
            val store = CaptureStore(context)
            val base = store.masters() ?: return
            val had = base.optJSONArray("projects") ?: return
            val out = JSONArray()
            for (i in 0 until had.length()) {
                val p = had.optJSONObject(i) ?: continue
                if (!(p.optBoolean(FROM_S5) && p.optString("project") in keys)) out.put(p)
            }
            if (out.length() == had.length()) return
            base.put("projects", out)
            store.saveMasters(base)
        }
    }

    /** Drop every project an S5 read added (sign-out): the next person sees only their own. */
    fun forget(context: Context) {
        runCatching {
            val store = CaptureStore(context)
            val base = store.masters() ?: return
            val had = base.optJSONArray("projects") ?: return
            val out = JSONArray()
            for (i in 0 until had.length()) {
                val p = had.optJSONObject(i) ?: continue
                if (!p.optBoolean(FROM_S5)) out.put(p)
            }
            base.put("projects", out)
            store.saveMasters(base)
        }
    }

    /** Marks a masters project added from S5's list, as opposed to an ERP bootstrap's. Catalogue reads it: such an
     *  entry carries no site name of its own, so its site is S5's, else this phone's own row's. */
    internal const val FROM_S5 = "from_s5"
    /** The client folder for an S5 project nobody has named a customer for: an identity value,
     *  stored and compared in English, SHOWN through Masters.client_name (port 61c slice M6). */
    const val NO_CLIENT = "(no client)" // text:value a stored bucket value, shown through Masters.client_name
}
