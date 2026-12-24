package com.ramadanrise.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseOptions
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.core.AppClock
import com.ramadanrise.app.core.GroupScore
import com.ramadanrise.app.core.NameCheck
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.Standing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** One person on a group's board, as they last synced. */
data class Member(
    val uid: String,
    val name: String,
    val points: Int,
    /** The Hijri year [points] belong to. */
    val season: Int,
    val week: Int,
    val weekKey: String,
    val streak: Int,
    val fasts: Int,
    val updated: Long = 0,
) {
    fun pointsFor(season: Int) = if (this.season == season) points else 0
    fun weekFor(key: String) = if (weekKey == key) week else 0
    fun fastsFor(season: Int) = if (this.season == season) fasts else 0
}

/** A private group. Its invite code is its id; only members can read it. */
data class Group(val code: String, val name: String, val owner: String, val season: Int, val members: List<Member>)

/** A group this phone is in, kept on the phone so the list shows without a network. */
data class GroupRef(val code: String, val name: String, val owned: Boolean)

/** What this phone shares with its groups: a name and a [Standing], nothing more. */
data class Entry(val name: String, val standing: Standing, val season: Int) {
    /** Changes whenever something a board shows changes, so unchanged entries are not sent again. */
    val fingerprint: String get() = "$name|$season|${standing.points}|${standing.week}|${standing.weekKey}|${standing.streak}|${standing.fasts}"
}

enum class GroupProblem { NOT_SET_UP, OFFLINE, NO_SUCH_GROUP, DENIED, FAILED }

class GroupException(val problem: GroupProblem, cause: Throwable? = null) : Exception(problem.name, cause)

/** Where groups live: Firebase, or made-up groups in a test build without a server. */
interface GroupBackend {
    /** True when nothing leaves the phone and the other members are made up. */
    val demo: Boolean
    suspend fun uid(): String
    suspend fun create(code: String, name: String, entry: Entry): Group
    suspend fun join(code: String, entry: Entry): Group
    /** Calls [onGroup] now and on every change; null when the group is gone. Close the result to stop. */
    fun watch(code: String, onGroup: (Group?) -> Unit, onError: (GroupException) -> Unit): AutoCloseable
    suspend fun push(code: String, entry: Entry)
    /** Takes [who] out of the group: yourself (leaving), or, if you own it, anyone, who then can't join again. */
    suspend fun remove(code: String, who: String)
    suspend fun delete(code: String)
    suspend fun report(code: String, member: Member, reason: String)
    /** Deletes this phone's anonymous account on the server. */
    suspend fun forgetMe()
}

/** Waits for a Play services task without pulling in another library. */
suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { t ->
        val e = t.exception
        when {
            e != null -> cont.resumeWithException(e)
            t.isCanceled -> cont.cancel()
            else -> cont.resume(t.result)
        }
    }
}

/**
 * Groups in Firestore, signed in anonymously: no email, no phone number, no password. The rules in
 * firebase/firestore.rules let only members read a group and let each member write only their own entry.
 */
class FirebaseGroups(ctx: Context) : GroupBackend {
    companion object {
        val configured: Boolean
            get() = BuildConfig.FB_API_KEY.isNotBlank() && BuildConfig.FB_APP_ID.isNotBlank() && BuildConfig.FB_PROJECT_ID.isNotBlank()
    }

    private val app: FirebaseApp = FirebaseApp.getApps(ctx).firstOrNull() ?: FirebaseApp.initializeApp(
        ctx,
        FirebaseOptions.Builder()
            .setApiKey(BuildConfig.FB_API_KEY)
            .setApplicationId(BuildConfig.FB_APP_ID)
            .setProjectId(BuildConfig.FB_PROJECT_ID)
            .build(),
    )
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance(app) }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(app) }

    override val demo = false

    /** Runs a server call; a write made offline waits for the network, so give up after a while and say so. */
    private suspend fun <T> wrap(block: suspend () -> T): T = try {
        withTimeout(20_000) { block() }
    } catch (e: TimeoutCancellationException) {
        throw GroupException(GroupProblem.OFFLINE, e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: GroupException) {
        throw e
    } catch (e: FirebaseFirestoreException) {
        throw GroupException(
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> GroupProblem.OFFLINE
                FirebaseFirestoreException.Code.NOT_FOUND -> GroupProblem.NO_SUCH_GROUP
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> GroupProblem.DENIED
                else -> GroupProblem.FAILED
            },
            e,
        )
    } catch (e: FirebaseNetworkException) {
        throw GroupException(GroupProblem.OFFLINE, e)
    } catch (e: Exception) {
        throw GroupException(GroupProblem.FAILED, e)
    }

    override suspend fun uid(): String = auth.currentUser?.uid ?: wrap {
        auth.signInAnonymously().await().user?.uid ?: throw GroupException(GroupProblem.FAILED)
    }

    private fun doc(code: String) = db.collection("groups").document(code)

    private fun Entry.toMap(): Map<String, Any> = mapOf(
        "n" to name, "p" to standing.points, "y" to season, "w" to standing.week, "wk" to standing.weekKey,
        "s" to standing.streak, "f" to standing.fasts, "t" to FieldValue.serverTimestamp(),
    )

    override suspend fun create(code: String, name: String, entry: Entry): Group {
        val me = uid()
        wrap {
            doc(code).set(
                mapOf(
                    "name" to name, "owner" to me, "created" to FieldValue.serverTimestamp(),
                    "season" to entry.season, "members" to mapOf(me to entry.toMap()),
                ),
            ).await()
        }
        return fetch(code)
    }

    override suspend fun join(code: String, entry: Entry): Group {
        val me = uid()
        // A group you are not in can't be read, so joining is a write of your own entry; the rules refuse it
        // for a code that doesn't exist or a group that is full.
        wrap { doc(code).update(FieldPath.of("members", me), entry.toMap()).await() }
        return fetch(code)
    }

    private suspend fun fetch(code: String): Group = wrap { parse(doc(code).get().await()) } ?: throw GroupException(GroupProblem.NO_SUCH_GROUP)

    override fun watch(code: String, onGroup: (Group?) -> Unit, onError: (GroupException) -> Unit): AutoCloseable {
        val reg = doc(code).addSnapshotListener { snap, e ->
            when {
                e != null -> onError(
                    GroupException(if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) GroupProblem.DENIED else GroupProblem.FAILED, e),
                )
                snap != null -> onGroup(parse(snap))
            }
        }
        return AutoCloseable { reg.remove() }
    }

    override suspend fun push(code: String, entry: Entry) {
        val me = uid()
        wrap { doc(code).update(FieldPath.of("members", me), entry.toMap()).await() }
    }

    override suspend fun remove(code: String, who: String) {
        val me = uid()
        wrap {
            if (who == me) {
                doc(code).update(FieldPath.of("members", who), FieldValue.delete()).await()
            } else {
                // Barred as well, so their phone's next sync can't quietly add them back.
                doc(code).update(FieldPath.of("members", who), FieldValue.delete(), FieldPath.of("banned", who), true).await()
            }
        }
    }

    override suspend fun delete(code: String) {
        wrap { doc(code).delete().await() }
    }

    override suspend fun report(code: String, member: Member, reason: String) {
        val me = uid()
        wrap {
            db.collection("reports").add(
                mapOf(
                    "group" to code, "member" to member.uid, "name" to member.name.take(24),
                    "reason" to reason.take(40), "by" to me, "created" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
    }

    override suspend fun forgetMe() {
        val user = auth.currentUser ?: return
        try {
            user.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            throw GroupException(GroupProblem.OFFLINE, e)
        } catch (e: Exception) {
            // Firebase can refuse to delete a sign-in that isn't recent, and an anonymous one can't be renewed.
            // Its group entries are already gone; signing out leaves an ID with nothing attached.
        }
        auth.signOut()
    }

    private fun parse(s: DocumentSnapshot): Group? {
        if (!s.exists()) return null
        val members = (s.get("members") as? Map<*, *>).orEmpty().mapNotNull { (k, v) ->
            val m = v as? Map<*, *> ?: return@mapNotNull null
            fun int(key: String) = (m[key] as? Number)?.toInt() ?: 0
            Member(
                uid = k as? String ?: return@mapNotNull null,
                name = m["n"] as? String ?: "",
                points = int("p"), season = int("y"), week = int("w"), weekKey = m["wk"] as? String ?: "",
                streak = int("s"), fasts = int("f"), updated = (m["t"] as? Timestamp)?.toDate()?.time ?: 0L,
            )
        }
        return Group(
            code = s.id,
            name = s.getString("name") ?: "",
            owner = s.getString("owner") ?: "",
            season = s.getLong("season")?.toInt() ?: 0,
            members = members,
        )
    }
}

/**
 * Made-up groups for a test build without a Firebase project, so the screens can be tried. Nothing leaves the
 * phone and every other member is invented; the screens say so.
 */
class SampleGroups : GroupBackend {
    override val demo = true
    private val me = "me"
    private val groups = LinkedHashMap<String, Group>()
    private val watchers = HashMap<String, MutableList<(Group?) -> Unit>>()

    override suspend fun uid() = me

    private fun people(entry: Entry): List<Member> {
        val names = listOf("Ammi", "Abbu", "Sara", "Bilal", "Zainab", "Hamza")
        // Before Ramadan nobody has Ramadan points yet.
        val scale = if (entry.standing.points == 0) 0f else entry.standing.points.coerceAtLeast(60).toFloat()
        val factors = listOf(1.12f, 0.94f, 1.31f, 0.71f, 1.02f, 0.55f)
        return names.mapIndexed { i, n ->
            Member(
                uid = "sample_$i", name = n, points = (scale * factors[i]).toInt(), season = entry.season,
                week = (entry.standing.week.coerceAtLeast(20) * factors[(i + 2) % 6]).toInt(), weekKey = entry.standing.weekKey,
                streak = listOf(9, 4, 15, 2, 7, 1)[i], fasts = if (entry.standing.fasts > 0) (entry.standing.fasts * factors[i]).toInt().coerceAtMost(30) else 0,
            )
        }
    }

    private fun mine(entry: Entry) = Member(me, entry.name, entry.standing.points, entry.season, entry.standing.week, entry.standing.weekKey, entry.standing.streak, entry.standing.fasts)

    private fun put(g: Group) {
        groups[g.code] = g
        watchers[g.code]?.forEach { it(g) }
    }

    override suspend fun create(code: String, name: String, entry: Entry): Group =
        Group(code, name, me, entry.season, listOf(mine(entry))).also(::put)

    private fun ensure(code: String, entry: Entry): Group {
        val g = groups[code] ?: Group(code, if (code == Groups.SAMPLE_CODE) "Khan family" else "Friends", "sample_1", entry.season, people(entry))
        return g.copy(members = g.members.filter { it.uid != me } + mine(entry)).also(::put)
    }

    override suspend fun join(code: String, entry: Entry): Group = ensure(code, entry)

    override fun watch(code: String, onGroup: (Group?) -> Unit, onError: (GroupException) -> Unit): AutoCloseable {
        watchers.getOrPut(code) { mutableListOf() }.add(onGroup)
        // The sample group is there from the start, so a test build has something to show.
        if (groups[code] == null && code == Groups.SAMPLE_CODE) ensure(code, Groups.myEntry())
        onGroup(groups[code])
        return AutoCloseable { watchers[code]?.remove(onGroup) }
    }

    override suspend fun push(code: String, entry: Entry) {
        val g = groups[code] ?: ensure(code, entry)
        put(g.copy(members = g.members.map { if (it.uid == me) mine(entry) else it }))
    }

    override suspend fun remove(code: String, who: String) {
        val g = groups[code] ?: return
        if (who == me) {
            groups.remove(code)
            watchers[code]?.forEach { it(null) }
        } else {
            put(g.copy(members = g.members.filter { it.uid != who }))
        }
    }

    override suspend fun delete(code: String) {
        groups.remove(code)
        watchers[code]?.forEach { it(null) }
    }

    override suspend fun report(code: String, member: Member, reason: String) = Unit

    override suspend fun forgetMe() {
        groups.clear()
    }
}

/**
 * The groups this phone is in, the rules it agreed to, the members it hid, and keeping its own entry up to date.
 * Groups are optional and off until the person starts or joins one.
 */
object Groups {
    /** Invite codes: no 0/O, 1/I/L, so a code read aloud or typed from a screenshot can't be mistaken. */
    const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 6
    const val MAX_MEMBERS = 50
    const val SAMPLE_CODE = "KHAN27"
    const val NAME_MAX = 24
    const val GROUP_NAME_MAX = 40
    private const val PUSH_EVERY_MS = 15 * 60 * 1000L

    private var prefs: SharedPreferences? = null
    @Volatile var backend: GroupBackend? = null
        private set

    val available: Boolean get() = backend != null
    val demo: Boolean get() = backend?.demo == true

    private val _mine = MutableStateFlow<List<GroupRef>>(emptyList())
    val mine: StateFlow<List<GroupRef>> get() = _mine
    private val _agreed = MutableStateFlow(false)
    val agreed: StateFlow<Boolean> get() = _agreed
    private val _hidden = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val hidden: StateFlow<Map<String, Set<String>>> get() = _hidden

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val random = SecureRandom()

    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.applicationContext.getSharedPreferences("groups", Context.MODE_PRIVATE)
        prefs = p
        backend = when {
            FirebaseGroups.configured -> runCatching { FirebaseGroups(ctx.applicationContext) }.getOrNull()
            BuildConfig.DEBUG -> SampleGroups()
            else -> null
        }
        load(p)
        if (demo && _mine.value.isEmpty()) remember(GroupRef(SAMPLE_CODE, "Khan family", owned = false))
    }

    /** For tests: a fresh state on [b] (null hides groups). */
    fun resetForTests(ctx: Context, b: GroupBackend?) {
        val p = ctx.applicationContext.getSharedPreferences("groups", Context.MODE_PRIVATE)
        p.edit { clear() }
        prefs = p
        backend = b
        load(p)
    }

    private fun load(p: SharedPreferences) {
        _mine.value = runCatching {
            val a = JSONArray(p.getString("list", "[]"))
            (0 until a.length()).map { i -> a.getJSONObject(i).let { GroupRef(it.getString("code"), it.getString("name"), it.optBoolean("owned")) } }
        }.getOrDefault(emptyList())
        _agreed.value = p.getBoolean("agreed", false)
        _hidden.value = _mine.value.associate { it.code to (p.getStringSet("hidden_${it.code}", emptySet()) ?: emptySet()).toSet() }
    }

    private fun save() {
        val a = JSONArray()
        _mine.value.forEach { a.put(JSONObject().put("code", it.code).put("name", it.name).put("owned", it.owned)) }
        prefs?.edit { putString("list", a.toString()) }
    }

    private fun remember(ref: GroupRef) {
        _mine.value = _mine.value.filter { it.code != ref.code } + ref
        save()
    }

    private fun forget(code: String) {
        _mine.value = _mine.value.filter { it.code != code }
        prefs?.edit { remove("hidden_$code"); remove("sent_$code") }
        _hidden.value = _hidden.value - code
        save()
    }

    fun agree() {
        _agreed.value = true
        prefs?.edit { putBoolean("agreed", true) }
    }

    fun hide(code: String, uid: String) {
        val now = (_hidden.value[code] ?: emptySet()) + uid
        _hidden.value = _hidden.value + (code to now)
        prefs?.edit { putStringSet("hidden_$code", now) }
    }

    fun unhideAll(code: String) {
        _hidden.value = _hidden.value - code
        prefs?.edit { remove("hidden_$code") }
    }

    fun normalise(input: String): String = input.uppercase().filter { it in ALPHABET }.take(CODE_LENGTH)

    fun isCode(code: String) = code.length == CODE_LENGTH && code.all { it in ALPHABET }

    private fun newCode(): String = String(CharArray(CODE_LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    /** Today in the chosen city, through the test clock in test builds. */
    fun today(): LocalDate = AppClock.today(ZoneId.of(Repo.settings.value.timeConfig().city.zone))

    /** The Ramadan whose points boards show, the same one the rest of the app is about. */
    fun season(): Int = RamadanCalendar.relevant(today(), Repo.settings.value).hijriYear

    /** Before Ramadan starts, boards open on this week, since nobody has Ramadan points yet. */
    fun beforeRamadan(): Boolean = today().isBefore(RamadanCalendar.relevant(today(), Repo.settings.value).start)

    fun myEntry(): Entry {
        val s = Repo.settings.value
        val today = today()
        val period = RamadanCalendar.relevant(today, s)
        val standing = GroupScore.standing(today, Repo.book.value, Repo.log(period.hijriYear), period)
        return Entry(s.displayName.trim(), standing, period.hijriYear)
    }

    private fun need(): GroupBackend = backend ?: throw GroupException(GroupProblem.NOT_SET_UP)

    suspend fun myUid(): String = need().uid()

    suspend fun create(name: String): Group {
        val b = need()
        val entry = myEntry()
        // A clash with an existing code is refused by the rules; try a few fresh codes.
        repeat(4) {
            try {
                val g = b.create(newCode(), name.trim(), entry)
                remember(GroupRef(g.code, g.name, owned = true))
                prefs?.edit { putString("sent_${g.code}", entry.fingerprint) }
                return g
            } catch (e: GroupException) {
                if (e.problem != GroupProblem.DENIED) throw e
            }
        }
        throw GroupException(GroupProblem.FAILED)
    }

    suspend fun join(code: String): Group {
        val entry = myEntry()
        val g = need().join(code, entry)
        val me = need().uid()
        remember(GroupRef(g.code, g.name, owned = g.owner == me))
        prefs?.edit { putString("sent_${g.code}", entry.fingerprint) }
        return g
    }

    suspend fun leave(code: String) {
        val b = need()
        try {
            b.remove(code, b.uid())
        } catch (e: GroupException) {
            // Already gone or already removed: either way we're out.
            if (e.problem != GroupProblem.NO_SUCH_GROUP && e.problem != GroupProblem.DENIED) throw e
        }
        forget(code)
    }

    suspend fun deleteGroup(code: String) {
        need().delete(code)
        forget(code)
    }

    suspend fun removeMember(code: String, uid: String) = need().remove(code, uid)

    /** Reports a member to the developer and hides them from this phone's board. */
    suspend fun report(code: String, member: Member, reason: String) {
        need().report(code, member, reason)
        hide(code, member.uid)
    }

    /** The board of a group whose owner removed us, or that was deleted: drop it from the list. */
    fun gone(code: String) = forget(code)

    /**
     * Sends this phone's entry to each group it's in whose copy is out of date. At most every 15 minutes, unless
     * [force] is set (opening a board).
     */
    suspend fun sync(force: Boolean = false) {
        val b = backend ?: return
        val p = prefs ?: return
        if (_mine.value.isEmpty()) return
        val entry = myEntry()
        // A name changed elsewhere (it's also the certificate name) that boards can't take: keep the last one.
        if (NameCheck.problem(entry.name, NAME_MAX) != null) return
        val now = System.currentTimeMillis()
        if (!force && now - p.getLong("last_sync", 0) < PUSH_EVERY_MS) return
        p.edit { putLong("last_sync", now) }
        for (ref in _mine.value) {
            if (p.getString("sent_${ref.code}", null) == entry.fingerprint) continue
            try {
                b.push(ref.code, entry)
                p.edit { putString("sent_${ref.code}", entry.fingerprint) }
            } catch (e: GroupException) {
                when (e.problem) {
                    GroupProblem.NO_SUCH_GROUP, GroupProblem.DENIED -> forget(ref.code)
                    else -> return
                }
            }
        }
    }

    /** Called when the app comes to the front; quietly does nothing when offline or not in a group. */
    fun syncSoon() {
        if (!available || _mine.value.isEmpty()) return
        scope.launch { runCatching { sync() } }
    }

    /**
     * Deletes everything groups keep about this phone: its entry in every group, the groups it started (for
     * everyone), and its anonymous account. What is on the phone itself is untouched.
     */
    suspend fun deleteMyData() {
        val b = need()
        for (ref in _mine.value.toList()) {
            try {
                if (ref.owned) b.delete(ref.code) else b.remove(ref.code, b.uid())
            } catch (e: GroupException) {
                if (e.problem == GroupProblem.OFFLINE) throw e
            }
        }
        b.forgetMe()
        _mine.value = emptyList()
        _hidden.value = emptyMap()
        _agreed.value = false
        prefs?.edit { clear() }
    }
}
