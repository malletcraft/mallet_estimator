package com.malletcrafts.interiorestimate.pano

/**
 * What the PUBLIC copy of the app sends to S5 QUOTE, and how it reads S5's answer
 * (the contract: mcft-interior-estimate docs/public-send.md; DESIGN-public-signin.md §24).
 *
 * The public copy uses the staff uploader, its queue and its back-off; this object is the ONE place
 * where the two differ: the address (no project in it - S5 makes the project from the Google account),
 * the limits S5 states, what is left out (only Survey and Wish list go), and what a refusal means.
 * Pure: no Android, no network, no text table - the notes it names are stored English, rendered by
 * [UploadNote.line].
 */
object PublicSend {
    const val PREFIX = "/api/public/rooms/" // text:value S5's public address, never shown
    const val BEARER = "Bearer " // text:value the Authorization header's scheme, never shown

    /** The record as sent: S5 refuses a longer one (413). Checked in BYTES here, the stricter count. */
    const val RECORD_MAX = 2_097_152

    /** One picture: S5 refuses a larger JPEG (413). */
    const val IMAGE_MAX = 8_388_608

    /** Reading keys in one PATCH: S5 refuses more (400). */
    const val READINGS_MAX = 500

    private const val KEY_W = "w" // text:value a key of the prep file, never shown
    private const val KEY_ACTUAL = "actual" // text:value a key of the prep file, never shown
    private const val KEY_CODE = "code" // text:value a key of a mark, never shown
    private const val KEY_T = "t" // text:value a key of a mark, never shown
    private const val KEY_STATUS = "status" // text:value S5's wire key
    private const val KEY_QUOTA = "quota" // text:value S5's wire key
    private const val KEY_USED = "used" // text:value S5's wire key
    private val LISTS = listOf(Layers.ELS, Layers.MEAS, Layers.CHAIN_LIST)

    /**
     * The public address of the staff address [segments] ([AsIsPath.record], [AsIsPath.image],
     * [AsIsPath.readings]): the same list WITHOUT its first segment, the project.
     */
    fun path(segments: List<String>, enc: (String) -> String): String =
        PREFIX + segments.drop(1).joinToString("/") { enc(it) } // text:value an address separator, never shown

    /**
     * S5's rule for a room name, checked before anything is sent: 1 to [AsIsPath.ROOM_MAX] UTF-16
     * units and no lone surrogate. A longer name is refused, never cut.
     */
    fun roomOk(room: String): Boolean {
        if (room.isEmpty() || room.length > AsIsPath.ROOM_MAX) return false
        var i = 0
        while (i < room.length) {
            val ch = room[i]
            if (ch.isHighSurrogate()) {
                if (i + 1 >= room.length || !room[i + 1].isLowSurrogate()) return false
                i += 2
            } else {
                if (ch.isLowSurrogate()) return false
                i++
            }
        }
        return true
    }

    @Suppress("UNCHECKED_CAST")
    private fun asMap(v: Any?): Map<String, Any?>? = v as? Map<String, Any?>

    /**
     * A mark as it goes out: without the keys S5 takes off a public account's record - and without the
     * words of an Office only note, which S5 would keep with their marker gone.
     */
    private fun clean(m: Map<String, Any?>): Map<String, Any?> {
        val out = LinkedHashMap(m)
        out.remove(MarkLife.KEY_ACT)
        out.remove(MarkLife.KEY_WHY)
        val life = out[MarkLife.KEY_LIFE]
        if (life != MarkLife.EXIST && life != MarkLife.WISH && life != MarkLife.DROP) out.remove(MarkLife.KEY_LIFE)
        if (MarkLife.isOffice(out)) { out.remove(MarkLife.KEY_VIS); out.remove(MarkLife.KEY_NOTE) }
        return out
    }

    /** An Office only Note: a Note mark is nothing but its words, so it is left out whole. */
    private fun officeNote(m: Map<String, Any?>): Boolean = m[KEY_T] == MarkLife.NOTE_TYPE && MarkLife.isOffice(m)

    private fun kept(list: List<*>): List<Any?> {
        val out = ArrayList<Any?>(list.size)
        for (e in list) {
            val m = asMap(e)
            if (m == null) out.add(e) else if (Layers.of(m) != Layers.VENDOR && !officeNote(m)) out.add(clean(m))
        }
        return out
    }

    /**
     * The prep file as the public copy sends it - Survey and Wish list only: no mark, line or chain of
     * the Vendor review layer, no vendor's answers, no figure of a Vendor review mark in the file's own
     * `actual` (S5 neither checks nor strips that map), and none of the keys S5 takes off (a mark's `act`,
     * its `why`, a `life` that is not exist / wish / drop, `vis: office`). AN OFFICE ONLY NOTE STAYS ON
     * THE PHONE: the words go with the marker (S5 takes off the marker alone), the mark and its figures
     * still go, and a Note mark that is Office only is left out whole. Everything else goes as it is.
     * [file] is not changed.
     */
    fun prep(file: Map<String, Any?>): LinkedHashMap<String, Any?> {
        val out = LinkedHashMap(file)
        val w = asMap(file[KEY_W]) ?: return out
        val surfaces = LinkedHashMap<String, Any?>()
        for ((name, v) in w) {
            val s = asMap(v)
            if (s == null) { surfaces[name] = v; continue }
            val t = LinkedHashMap<String, Any?>()
            for ((k, x) in s) {
                if (k == Layers.KEY_ANSWERS) continue
                t[k] = if (k in LISTS && x is List<*>) kept(x) else x
            }
            surfaces[name] = t
        }
        out[KEY_W] = surfaces
        asMap(file[KEY_ACTUAL])?.let { out[KEY_ACTUAL] = figures(it, vendorCodes(file)) }
        return out
    }

    /** The codes of the Vendor review marks in [file]: their figures are not sent either. */
    fun vendorCodes(file: Map<String, Any?>): Set<String> {
        val out = LinkedHashSet<String>()
        val w = asMap(file[KEY_W]) ?: return out
        for (v in w.values) {
            val s = asMap(v) ?: continue
            for (k in LISTS) for (e in (s[k] as? List<*>).orEmpty()) {
                val m = asMap(e) ?: continue
                if (Layers.of(m) == Layers.VENDOR) (m[KEY_CODE] as? String)?.let { out.add(it) }
            }
        }
        return out
    }

    /** [local] without the figures of the [vendor] marks (a reading's key is `<mark code>.<measure>`). */
    fun <V> figures(local: Map<String, V>, vendor: Set<String>): Map<String, V> =
        if (vendor.isEmpty()) local else local.filterKeys { it.substringBefore('.') !in vendor }

    /** [p] in parts of at most [READINGS_MAX] keys, each with its own `base`; [p] itself when it fits. */
    fun chunks(p: Readings.Push): List<Readings.Push> =
        if (p.set.size <= READINGS_MAX) listOf(p)
        else p.set.keys.chunked(READINGS_MAX).map { keys ->
            Readings.Push(keys.associateWith { p.set[it] }, keys.associateWith { p.base[it] })
        }

    /**
     * Why a public copy's room is not being sent, as a stored note. An APPROVED account waits for one
     * thing only: a Google token.
     */
    fun waiting(p: PublicSignin.Phase, status: PublicSignin.Status?): String = when (p) {
        PublicSignin.Phase.SIGNED_OUT -> UploadNote.PUBLIC_SIGN_IN
        PublicSignin.Phase.NOT_ASKED -> UploadNote.PUBLIC_ASK
        PublicSignin.Phase.PENDING -> UploadNote.PUBLIC_PENDING
        PublicSignin.Phase.APPROVED -> UploadNote.PUBLIC_SIGN_IN_AGAIN
        PublicSignin.Phase.CLOSED -> when (status) {
            PublicSignin.Status.DECLINED -> UploadNote.PUBLIC_DECLINED
            PublicSignin.Status.REMOVED -> UploadNote.PUBLIC_REMOVED
            else -> UploadNote.PUBLIC_FULL
        }
    }

    /**
     * How a send ends on an answer only a public account gets. [note] is stored and shown; [again]
     * says the job is taken up again by itself once the account may send (after MCFT approves, after
     * a new sign-in) - never the storage refusal, which a new Save sends again; [status] is the
     * account's state as S5 named it, when it did.
     */
    class End(val note: String, val again: Boolean, val status: PublicSignin.Status? = null)

    /**
     * The end of a send for S5's answer [code] / [body], or null where the uploader's own rule holds
     * (a 4xx but 408 and 429 is final and shows S5's sentence; the rest is tried again later).
     * 401: the Google token was refused. 403 with a `status`: the account is not approved (any more).
     * 413 with `quota` and `used`: the account's storage with MCFT is full.
     */
    fun end(r: AlbumWire.Read, code: Int, body: Any?): End? = when (code) {
        401 -> End(UploadNote.PUBLIC_SIGN_IN_AGAIN, again = true)
        403 -> PublicSignin.Status.of(r.field(body, KEY_STATUS) as? String)
            ?.takeIf { it != PublicSignin.Status.APPROVED }
            ?.let { End(waiting(PublicSignin.phase(true, it), it), again = true, status = it) }
        413 -> {
            val quota = AlbumWire.long(r.field(body, KEY_QUOTA))
            val used = AlbumWire.long(r.field(body, KEY_USED))
            if (quota == null || used == null) null else End(UploadNote.storageFull(used, quota), again = false)
        }
        else -> null
    }

    /**
     * ONE fresh token for a 401, then the same request ONCE more - never a loop: [call] runs; when it
     * fails with what [is401] names and [fresh] brought a new token, [call] runs a second time and
     * whatever that gives is the answer. Inline, so that [fresh] may wait for Google.
     */
    inline fun <T> freshOnce(is401: (Exception) -> Boolean, fresh: () -> Boolean, call: () -> T): T =
        try {
            call()
        } catch (e: Exception) {
            if (!is401(e) || !fresh()) throw e
            call()
        }
}
