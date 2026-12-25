package com.malletcrafts.interiorestimate

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.malletcrafts.interiorestimate.pano.AsIsPath
import com.malletcrafts.interiorestimate.pano.FaceFile
import com.malletcrafts.interiorestimate.pano.PublicRestore
import com.malletcrafts.interiorestimate.pano.PublicSend
import com.malletcrafts.interiorestimate.pano.PublicSignin
import com.malletcrafts.interiorestimate.pano.SurveyPrep
import com.malletcrafts.interiorestimate.pano.TourDemo
import com.malletcrafts.interiorestimate.pano.TreeNav
import com.malletcrafts.interiorestimate.pano.i18n.Tx
import java.io.File
import java.io.IOException
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * THE PUBLIC COPY: A PERSON'S OWN ROOMS COME BACK FROM S5 (Amit, 24 Dec 2026: "when i reinstalled the apk app (stage) i can
 * not see the data which is available on s5 on apk"; the contract: mcft-interior-estimate docs/public-send.md section 4;
 * DESIGN-public-signin.md §26). An approved account's captures are listed, and each one this phone does not hold is read --
 * its record, then its pictures, one request at a time -- and filed as a capture of this phone. What is asked for and what a
 * capture becomes is :pano's (PublicRestore); this makes the calls and files the room.
 *
 * NOTHING ON THE PHONE IS OVERWRITTEN, not even partly: a capture whose id this phone has is not asked for, everything of one
 * that comes is written where nothing reads it, and its row -- without which no screen and no send knows of it -- goes in
 * last, in one step. A job that ends in the middle leaves no half room, and the pictures it had are not fetched again.
 *
 * It runs once for each sign-in by itself ([start], from the sync), and whenever the person asks for it in the drawer. What
 * was deleted on this phone comes back only when asked for ([deleted]) -- so after an update from a build that noted no
 * deletes, on a phone that holds rooms already, they are counted and offered ([offer]), and wait for the tap.
 */
internal object RoomsBack {

    private const val TAG = "RoomsBack"
    private const val WORK = "mcft-rooms-back"
    /** The sign-in's own file, which no backup or device transfer carries: a new phone asks again, and nothing is "deleted" there. */
    private const val PREFS = "public_signin" // text:value a prefs file name, never shown
    private const val KEY_DONE = "rooms_back" // text:value a stored key, never shown
    private const val KEY_ASKED = "rooms_asked" // text:value a stored key, never shown
    private const val KEY_DUE = "rooms_due" // text:value a stored key, never shown
    private const val KEY_OFFER = "rooms_offer" // text:value a stored key, never shown
    private const val KEY_GONE = "rooms_deleted" // text:value a stored key, never shown

    /** How many of the rooms on their way are here; null when none is coming. */
    var progress by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    /** Moves whenever a room was filed, or went with MCFT's copy of it: the tree is read again. */
    var tick by mutableIntStateOf(0)
        private set

    fun moved() { tick++ }

    /** What the person who asked is told: that S5 is being asked, then that the rooms are here, or could not come. The banner says it and takes it away. */
    var said by mutableStateOf<((Tx) -> String)?>(null)

    /** They were told that some have not come: once for each time they ask, however often the job tries again. */
    @Volatile private var saidLater = false

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * [asked]: by the drawer's row, or the offer's button -- for every room, those deleted here until now with them; one
     * deleted from now on stays away, and the request stays until it is answered, whatever ends a run in between. By itself
     * ([asked] false) once for each sign-in, and a run that is on goes on.
     */
    fun start(context: Context, asked: Boolean = false) {
        if (asked) {
            saidLater = false
            prefs(context).edit().putBoolean(KEY_ASKED, true).remove(KEY_DONE).remove(KEY_GONE).remove(KEY_OFFER).apply()
            tick++
            said = { it.signin_checking }
            if (context.getSystemService(ConnectivityManager::class.java)?.activeNetwork == null) later(context)
        } else if (prefs(context).getString(KEY_DONE, null) == PublicAccount.read(context).email) return
        val req = OneTimeWorkRequestBuilder<RoomsBackWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK, if (asked) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, req)
    }

    /** The person has just signed in with an account: its rooms come by themselves (PublicRestore.comes). */
    fun signedIn(context: Context) = prefs(context).edit().putBoolean(KEY_DUE, true).apply()

    /** How many of the rooms that are offered still cannot be opened on this phone; 0: nothing is offered. Moves with [tick]. Reads the phone's storage: off the main thread. */
    fun offer(context: Context): Int = prefs(context).getStringSet(KEY_OFFER, null).orEmpty().let { ids -> if (ids.isEmpty()) 0 else closed(context, ids).size }

    /** "Not now": the drawer keeps its row. */
    fun notNow(context: Context) {
        prefs(context).edit().remove(KEY_OFFER).apply()
        tick++
    }

    /** Sign out: the next sign-in asks for its rooms again. What was deleted here stays deleted. */
    fun forget(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
        prefs(context).edit().remove(KEY_DONE).remove(KEY_ASKED).remove(KEY_DUE).remove(KEY_OFFER).apply()
        progress = null
    }

    private fun gone(context: Context): Set<String> = prefs(context).getStringSet(KEY_GONE, null).orEmpty().toSet()

    /** The person deleted [id] on this phone: it does not come back by itself. */
    fun deleted(context: Context, id: String) = prefs(context).edit().putStringSet(KEY_GONE, gone(context) + id).apply()

    /** S5 let nothing through: the sign-in is over, or the account is not let in. */
    private class Shut : Exception()

    /** One request with what the phone holds, alone on the line (AsIsUpload.PUBLIC_GATE); a 401 gets one new sign-in and one more try. */
    private suspend fun <T> ask(call: suspend (String) -> T): T {
        var with = PublicToken.current() ?: PublicToken.fresh() ?: throw Shut()
        try {
            return PublicSend.freshOnce({ (it as? AsIsUpload.HttpError)?.code == 401 }, { PublicToken.fresh(with)?.let { with = it; true } ?: false }) {
                AsIsUpload.PUBLIC_GATE.withLock { call(PublicSend.BEARER + with) }
            }
        } catch (e: AsIsUpload.HttpError) {
            if (e.code == 401) PublicToken.refused()
            if (e.code == 401 || e.code == 403) throw Shut()
            throw e
        }
    }

    private val host = BuildConfig.WEB_URL.trimEnd('/')
    private fun address(segments: List<String>) = host + PublicSend.path(segments) { AsIsUpload.seg(it) }

    /** S5's answer to one GET, as plain maps; null when S5 has nothing there (any more), or no such call. */
    private suspend fun get(address: String): Map<String, Any?>? = try {
        withContext(Dispatchers.IO) { SurveyPrepStore.toMap(JSONObject(ask { AsIsUpload.send("GET", address, it, null, null) })) }
    } catch (e: AsIsUpload.HttpError) {
        if (e.code == 404 || e.code == 405) null else throw e
    }

    /** One picture into [file]; false when S5 has it no more. */
    private suspend fun picture(address: String, file: File): Boolean {
        val b = ask { auth ->
            AsIsUpload.fetchBytes(address, auth, PublicSend.IMAGE_MAX).also {
                if (it.code != 200 && it.code != 404) throw AsIsUpload.HttpError(it.code, "picture")   // text:value a failed call's note, never shown
            }
        }
        if (b.code == 404) return false
        val bytes = b.bytes ?: throw IOException("a picture larger than S5 takes") // text:value a failed call's note, never shown
        withContext(Dispatchers.IO) {
            val part = File(file.path + ".part")
            part.writeBytes(bytes)
            if (!part.renameTo(file)) throw IOException("the picture could not be kept") // text:value a failed call's note, never shown
        }
        return true
    }

    /** [f]'s size in pixels, or null when it is no picture the phone can read. */
    private fun bounds(f: File): IntArray? = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        .also { BitmapFactory.decodeFile(f.path, it) }.takeIf { it.outWidth > 0 && it.outHeight > 0 }?.let { intArrayOf(it.outWidth, it.outHeight) }

    /**
     * Whether [c] can be opened on this phone: "Remove local copy" of the builds before 25 Dec 2026 left a row with neither its
     * picture nor its marks. One that is being filled again ([file]) is whole when its picture is there: that goes in last.
     */
    private fun whole(context: Context, c: CaptureStore.Capture): Boolean =
        File(c.panoPath).exists() || SurveyPrepStore(context).exists(c.deviceId) && PublicRooms.read(context, c.deviceId)?.filling != true

    /**
     * The rooms that are here and that no project of the tree lists ([isIn]), so nobody can open them: their project was deleted
     * on this phone, or a build before 25 Dec 2026 renamed it, and a room S5 had stayed behind.
     */
    private fun hidden(context: Context): List<CaptureStore.Capture> {
        val store = CaptureStore(context)
        val listed = Catalogue(context).projects(store.masters())
        return store.all().filter { c -> !TourDemo.isDemoCapture(c.deviceId) && listed.none { c.isIn(it) } }
    }

    /** Those of [ids] that cannot be opened here: not on this phone, not whole, or in no project the tree lists -- but not one that was deleted here. */
    private fun closed(context: Context, ids: Set<String>): Set<String> = ids - gone(context) -
        (CaptureStore(context).all().filter { whole(context, it) } - hidden(context).toSet()).map { it.deviceId }.toSet()

    /** [rooms], which are [hidden], listed again: each under the client it is filed under, in the project S5 has it in. On the main thread, where the catalogue is written. */
    private fun list(context: Context, rooms: List<CaptureStore.Capture>) {
        val store = CaptureStore(context)
        for (c in rooms) {
            val client = c.customerName.ifBlank { TreeNav.NO_CLIENT }
            store.setNames(c.deviceId, client, Catalogue(context).place(store.masters(), client, PublicRooms.placed(context, c), PublicRooms.called(context, c)))
        }
    }

    /** The hidden ones listed again, for a person who asked for their rooms -- but one that is to be filled first ([file]). How many. */
    private suspend fun relist(context: Context): Int = withContext(Dispatchers.Main) {
        hidden(context).filter { whole(context, it) }.also { list(context, it) }.size
    }

    /**
     * ONCE, AS THE FIRST BUILD STARTS THAT LISTS A PROJECT'S ROOMS BY ITS CLIENT TOO (TreeKeep.lists): the rooms only the title
     * showed, under another client's project, are listed under the client they are filed under -- a client renamed on a build
     * before run 420 left them behind under its old name. Nobody's client is changed: that is the person's to put right. What
     * no title showed stays hidden, for its project may have been deleted here.
     *
     * BY THE TREE A PUBLIC COPY LISTS: a staff sign-in that a staff build left on this phone is forgotten first
     * (S5Session.forgetStaff), for while it is stored a project stands under the client S5 names, and from then on under the one
     * the phone's own list has. AND ONCE MORE WHEREVER ONE IS FOUND: a staff build ran here since, signed in, and that one
     * lists rooms by their title alone -- noted before the sign-in goes, so that a start which is cut off there finds it again.
     */
    fun split(context: Context) {
        val cat = Catalogue(context)
        if (S5Session.staffHeld(context)) cat.split = false
        S5Session.forgetStaff(context)
        if (cat.split) return
        val titles = cat.projects(CaptureStore(context).masters()).map { it.title }
        list(context, hidden(context).filter { c -> titles.any { it.equals(c.projectTitle, true) } })
        cat.split = true
    }

    /** Every room that is wanted, one after another. True when none is left to come. */
    private suspend fun run(context: Context): Boolean {
        PublicSession.load(context)
        if (!PublicToken.ready) throw Shut()
        val me = PublicSession.look(now = true) ?: throw IOException("S5 did not say whose rooms") // text:value a failed call's note, tried again later
        if (!PublicSignin.canSend(PublicSignin.phase(true, me.status))) return true
        val asked = prefs(context).getBoolean(KEY_ASKED, false)
        val rows = PublicRestore.rows(get(host + PublicSend.LIST))
        // an S5 from before it gave rooms back: nothing to ask for, and nothing noted, so that a later one is asked
        if (rows == null) {
            if (asked) finished(context, null, asked) { it.send_rooms_later }
            return true
        }
        val all = CaptureStore(context).all()
        val here = all.filter { whole(context, it) }.map { it.deviceId }.toSet()
        val wanted = PublicRestore.wanted(rows, here, gone(context))
        val offered = closed(context, rows.map { it.capture }.toSet())
        if (!PublicRestore.comes(asked, prefs(context).getBoolean(KEY_DUE, false), all.isEmpty()) && offered.isNotEmpty()) {
            prefs(context).edit().putStringSet(KEY_OFFER, offered).apply()
            finished(context, PublicAccount.read(context).email, asked) { it.send_rooms_none }
            tick++
            return true
        }
        var came = if (asked) relist(context) else 0
        var left = 0
        for ((n, row) in wanted.withIndex()) {
            progress = n to wanted.size
            try {
                if (bring(context, row, me)) came++
            } catch (e: AsIsUpload.HttpError) {
                // S5 answered for this one room and would not give it now: the others go on
                Log.w(TAG, row.capture + ": " + e.message?.take(160)) // text:value log line
                left++
            }
        }
        progress = null
        if (left > 0) return false
        File(context.cacheDir, WORK).deleteRecursively()
        finished(context, PublicAccount.read(context).email, asked) { tx -> if (came == 0) tx.send_rooms_none else tx.send_rooms_back_x(came) }
        return true
    }

    private fun finished(context: Context, done: String?, asked: Boolean, words: (Tx) -> String) {
        prefs(context).edit().apply { if (done != null) putString(KEY_DONE, done) }.remove(KEY_ASKED).remove(KEY_DUE).apply()
        if (asked) said = words
    }

    /** A run ended with rooms still to come: said when they were asked for, and tried again by itself. */
    private fun later(context: Context) {
        progress = null
        if (saidLater || !prefs(context).getBoolean(KEY_ASKED, false)) return
        saidLater = true
        said = { it.send_rooms_later }
    }

    /** One capture, read whole and then filed. False when it went from S5 since the list, or is none this build can show. */
    private suspend fun bring(context: Context, row: PublicRestore.Row, me: PublicSignin.Me): Boolean {
        val who = PublicAccount.read(context).who
        val stored = PublicSend.stored(get(address(AsIsPath.record("", row.room, row.capture))) ?: return false) ?: throw IOException("S5's answer could not be read") // text:value a failed call's note, tried again later
        // kept by the record's version, so that a run that was stopped goes on, and a room sent anew meanwhile starts again
        val dir = File(context.cacheDir, WORK + "/" + row.capture + "/" + stored.version.filter { it.isLetterOrDigit() })
        dir.mkdirs()
        val files = LinkedHashMap<String, File>()
        val sizes = LinkedHashMap<String, IntArray>()
        for (s in row.images) {
            val f = File(dir, "$s.jpg")
            if (!f.isFile && !picture(address(AsIsPath.image("", row.room, row.capture, s)), f)) continue
            bounds(f)?.let { files[s] = f; sizes[s] = it }
        }
        val room = PublicRestore.room(row, stored, sizes, me.name, me.email, ZoneId.systemDefault())
        if (room == null) {
            Log.w(TAG, row.capture + ": not a room this build can show") // text:value log line
            return false
        }
        val filed = file(context, row.capture, who, room, stored, files, dir)
        if (filed) dir.parentFile?.deleteRecursively()
        return filed
    }

    /**
     * THE ROOM IS FILED: its survey prep, its picture, its project's row, then its figures and what S5 has of it -- nothing
     * reads any of them while the capture has no row -- and that row last; both rows on the main thread, where every other row
     * of this phone is written. It goes into the project S5 has it in, by client, title and site (Catalogue.place), so that
     * coming back changes nothing it is called there. [who] is the account it was read for: where another one signed in
     * meanwhile it is not filed.
     *
     * A row that is there meanwhile stays as it is. One that had lost its picture and its marks ([whole]) is given both. Where
     * what S5 has ([stored]) is this phone's own (PublicSend.earlier) it keeps its client, and its project if that is on the
     * list: a name that is another one here was changed since, and the next sync sends it.
     */
    private suspend fun file(context: Context, id: String, who: String?, room: PublicRestore.Room, stored: PublicSend.Stored, files: Map<String, File>, dir: File): Boolean = withContext(Dispatchers.IO) {
        val store = CaptureStore(context)
        val preps = SurveyPrepStore(context)
        fun there() = store.all().any { it.deviceId == id && whole(context, it) }
        if (there()) return@withContext false
        val shell = store.all().firstOrNull { it.deviceId == id }
        val pano = (shell?.let { File(it.panoPath) } ?: File(File(context.filesDir, "panos"), "$id.jpg")).also { it.parentFile?.mkdirs() }
        try {
            if (shell != null) PublicRooms.change(context, id) { it.filling = true }
            if (!preps.save(id, room.prep, room.l, room.w, room.h)) throw IOException("the marks could not be kept") // text:value a failed call's note, never shown
            // read back: what the pictures are cut by is what every later look at this file finds
            val prep = preps.load(id) ?: throw IOException("the marks could not be read back") // text:value a failed call's note, never shown
            val photo = files[AsIsPath.PHOTO].takeIf { room.kind == AsIsPath.KIND_PHOTO }
            val part = File(pano.path + ".part")
            if (photo != null) photo.copyTo(part, overwrite = true)
            else FaceFile.write(part, SurveyPrep.SURFACES.mapNotNull { s -> files[s]?.let { s to it } }.ifEmpty { listOf(FaceFile.NONE to blank(dir)) })
            if (!part.renameTo(pano)) throw IOException("the picture could not be kept") // text:value a failed call's note, never shown
            if (PublicAccount.read(context).who != who) throw Shut()
            val own = shell?.takeIf { PublicSend.earlier(stored, PublicRooms.read(context, id)?.before ?: 0L) }
            val row = withContext(Dispatchers.Main) {
                if (own != null && hidden(context).none { it.deviceId == id }) return@withContext own
                val client = own?.customerName ?: room.client ?: TreeNav.NO_CLIENT
                val title = Catalogue(context).place(store.masters(), client, room.site, room.title)
                val inches = SurveyPrep.inches(doubleArrayOf(room.l, room.w, room.h)).map { if (it.isFinite()) it else 0.0 }
                CaptureStore.Capture(
                    deviceId = id, project = "", projectTitle = title, customerName = client, room = room.room, stage = "",
                    captureDate = room.date, panoPath = pano.path, createdAt = room.taken.toEpochMilli(), state = "SYNCED", serverName = null, error = null, // text:value the store's state, a wire value
                    kind = room.kind, fov = 0.0, roomLengthIn = inches[0], roomWidthIn = inches[1], roomHeightIn = inches[2], work = room.work)
            }
            PublicRooms.restored(context, id, who, if (own != null) PublicSend.names(stored.record) else PublicRooms.names(context, row), room, prep, preps.loadSize(id), files.keys.map { AsIsPath.ownSurface(it) }.toSet())
            withContext(Dispatchers.Main) {
                if (shell == null) store.insert(row) else store.setNames(id, row.customerName, row.projectTitle)
                prefs(context).edit().putStringSet(KEY_GONE, gone(context) - id).apply()
                tick++
            }
            true
        } catch (e: Exception) {
            // nothing of it was ever seen: what was written goes, unless the capture is here after all
            if (shell != null || !there()) {
                runCatching { pano.delete() }
                preps.delete(id)
                if (shell == null) AsIsUpload.forget(context, id)
            }
            throw e
        }
    }

    /** A small black picture, for the tile of a room S5 has no picture of. */
    private fun blank(dir: File): File = File(dir, FaceFile.NONE + ".jpg").also { f ->
        val b = Bitmap.createBitmap(16, 12, Bitmap.Config.RGB_565)
        try { f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 80, it) } } finally { b.recycle() }
    }

    /** The job's one run, and what follows from how it ended. */
    internal suspend fun work(context: Context): Boolean = try {
        run(context).also { all -> if (!all) later(context) }
    } catch (e: Shut) {
        // the banner says what to do; the next sync that can send starts this again
        later(context)
        true
    } catch (e: kotlinx.coroutines.CancellationException) {
        progress = null
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "the rooms did not all come: " + e.javaClass.simpleName) // text:value log line, the type alone
        later(context)
        false
    }
}

class RoomsBackWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = if (RoomsBack.work(applicationContext)) Result.success() else Result.retry()
}
