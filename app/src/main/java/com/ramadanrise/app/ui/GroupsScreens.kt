package com.ramadanrise.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.GroupScore
import com.ramadanrise.app.core.NameCheck
import com.ramadanrise.app.data.Group
import com.ramadanrise.app.data.GroupException
import com.ramadanrise.app.data.GroupProblem
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Member
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import kotlinx.coroutines.launch

// ===================================================================== entry

/** The way in from Journey: your groups, and a way to start or join one. Shown only in builds where groups work. */
@Composable
fun GroupsEntryCard() {
    if (!Groups.available) return
    val nav = LocalNav.current
    val mine by Groups.mine.collectAsStateWithLifecycle()
    Section(L("Groups", "گروپس")) {
        mine.forEach { g ->
            LinkRow(g.name, { nav.open(Page.GROUP, g.code) }, sub = if (g.owned) L("You started this group", "یہ گروپ آپ نے بنایا") else null)
        }
        LinkRow(
            L("Start or join a group", "گروپ بنائیں یا شامل ہوں"), { nav.push(Page.GROUPS) },
            sub = if (mine.isEmpty()) L("Private boards with family and friends", "گھر والوں اور دوستوں کے ساتھ نجی بورڈ") else null,
        )
    }
}

// ================================================================= the list

private enum class Step { RULES, NAME, CREATE, JOIN, DELETE_DATA }

@Composable
fun problemText(p: GroupProblem): String = when (p) {
    GroupProblem.NOT_SET_UP -> L("Groups aren't available in this version of the app.", "ایپ کے اس ورژن میں گروپس دستیاب نہیں۔")
    GroupProblem.OFFLINE -> L("No connection. Check your internet and try again.", "انٹرنیٹ نہیں ملا۔ کنکشن چیک کر کے دوبارہ کوشش کریں۔")
    GroupProblem.NO_SUCH_GROUP, GroupProblem.DENIED ->
        L("That didn't work. Check the code; the group may also be full (50 people).", "یہ کام نہیں کیا۔ کوڈ چیک کریں؛ ہو سکتا ہے گروپ بھر چکا ہو (50 افراد)۔")
    GroupProblem.FAILED -> L("Something went wrong. Please try again.", "کچھ غلط ہو گیا۔ دوبارہ کوشش کریں۔")
}

@Composable
fun GroupsScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val mine by Groups.mine.collectAsStateWithLifecycle()
    val agreed by Groups.agreed.collectAsStateWithLifecycle()
    val settings by Repo.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf<Step?>(null) }
    // What to do once the rules are agreed and a name is set.
    var then by remember { mutableStateOf<Step?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<GroupProblem?>(null) }

    fun begin(next: Step) {
        error = null
        then = next
        step = when {
            !agreed -> Step.RULES
            NameCheck.problem(settings.displayName, Groups.NAME_MAX) != null -> Step.NAME
            else -> next
        }
    }

    fun run(block: suspend () -> Unit) {
        busy = true
        error = null
        scope.launch {
            try {
                block()
            } catch (e: GroupException) {
                error = e.problem
            } finally {
                busy = false
            }
        }
    }

    PageFrame(L("Groups", "گروپس"), action = L("Start a group", "گروپ بنائیں") to { if (!busy) begin(Step.CREATE) }) {
        if (Groups.demo) item { DemoNote() }
        item {
            Column {
                TitleText(L("Private groups for family and friends", "گھر والوں اور دوستوں کے لیے نجی گروپ"))
                Spacer(Modifier.height(6.dp))
                MutedText(
                    L(
                        "Keep each other going: a board of points and streaks. Only people with your invite code can join, and nobody sees which days were excused.",
                        "ایک دوسرے کا حوصلہ بڑھائیں: پوائنٹس اور تسلسل کا بورڈ۔ صرف دعوتی کوڈ والے شامل ہو سکتے ہیں، اور کسی کو پتا نہیں چلتا کہ کون سے دن عذر کے تھے۔",
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Link(L("Join with a code", "کوڈ سے شامل ہوں"), { if (!busy) begin(Step.JOIN) })
                if (busy) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(color = RiseColors.Tap, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    BodyText(problemText(it))
                }
            }
        }
        item {
            Section(L("Your groups", "آپ کے گروپ"), top = 16.dp) {
                if (mine.isEmpty()) {
                    MutedText(
                        L("You're not in a group yet. Start one and share the code, or ask someone for theirs.", "آپ ابھی کسی گروپ میں نہیں۔ گروپ بنا کر کوڈ بھیجیں، یا کسی سے ان کا کوڈ لیں۔"),
                        Modifier.padding(top = 12.dp),
                    )
                }
                mine.forEach { ref ->
                    LinkRow(
                        ref.name, { nav.open(Page.GROUP, ref.code) },
                        sub = L("Code ${ref.code}", "کوڈ ${ref.code}") + if (ref.owned) L(" · you started it", " · آپ نے بنایا") else "",
                    )
                }
            }
        }
        item {
            Section(L("Your name", "آپ کا نام"), sub = L("Your first name or a nickname. Also used on certificates.", "اپنا پہلا نام یا عرفی نام۔ اسناد پر بھی یہی لکھا جاتا ہے۔"), top = 16.dp) {
                LinkRow(
                    L("Name on boards", "بورڈ پر نام"), { then = null; step = Step.NAME },
                    value = settings.displayName.ifBlank { L("Not set", "نام نہیں رکھا") },
                )
            }
        }
        item { WhatIsShared() }
        item {
            Column {
                PointsLink()
                Link(L("Delete my group data", "میرا گروپ ڈیٹا حذف کریں"), { step = Step.DELETE_DATA })
            }
        }
    }

    when (step) {
        Step.RULES -> GroupRulesSheet(
            onAgree = {
                Groups.agree()
                step = if (NameCheck.problem(settings.displayName, Groups.NAME_MAX) != null) Step.NAME else then
            },
            onDismiss = { step = null },
        )
        Step.NAME -> NameSheet(
            current = settings.displayName,
            onSave = { name ->
                Repo.updateSettings { it.copy(displayName = name) }
                step = then
                Groups.syncSoon()
            },
            onDismiss = { step = null },
        )
        Step.CREATE -> TextSheet(
            title = L("Start a group", "گروپ بنائیں"),
            label = L("Group name, e.g. Khan family", "گروپ کا نام، مثلاً خان فیملی"),
            confirm = L("Create the group", "گروپ بنائیں"),
            max = Groups.GROUP_NAME_MAX,
            onDone = { name ->
                step = null
                run {
                    val g = Groups.create(name)
                    nav.open(Page.GROUP, g.code)
                }
            },
            onDismiss = { step = null },
        )
        Step.JOIN -> JoinSheet(
            onJoin = { code ->
                step = null
                run {
                    val g = Groups.join(code)
                    nav.open(Page.GROUP, g.code)
                }
            },
            onDismiss = { step = null },
        )
        Step.DELETE_DATA -> ConfirmSheet(
            title = L("Delete your group data?", "اپنا گروپ ڈیٹا حذف کریں؟"),
            body = L(
                "This removes you from every group, deletes the groups you started for everyone, and deletes your anonymous group ID. Your prayers, fasts and badges on this phone stay.",
                "اس سے آپ ہر گروپ سے نکل جائیں گے، آپ کے بنائے گروپ سب کے لیے حذف ہو جائیں گے، اور آپ کی گمنام گروپ آئی ڈی حذف ہو جائے گی۔ اس فون پر آپ کی نمازیں، روزے اور بیجز محفوظ رہیں گے۔",
            ),
            confirm = L("Delete my group data", "میرا گروپ ڈیٹا حذف کریں"),
            onConfirm = {
                step = null
                run {
                    Groups.deleteMyData()
                    toast(ctx, L("Your group data is deleted.", "آپ کا گروپ ڈیٹا حذف ہو گیا۔", lang))
                }
            },
            onDismiss = { step = null },
        )
        null -> Unit
    }
}

@Composable
private fun DemoNote() {
    MutedText(
        L(
            "Demo: this test build isn't connected to a server yet. The groups and people here are made up, and nothing leaves your phone.",
            "ڈیمو: یہ ٹیسٹ ورژن ابھی سرور سے منسلک نہیں۔ یہاں کے گروپ اور لوگ فرضی ہیں، اور کچھ بھی آپ کے فون سے باہر نہیں جاتا۔",
        ),
    )
}

/** How points are counted, so a board feels fair: a link that opens the table in a sheet. */
@Composable
fun PointsLink() {
    var open by rememberSaveable { mutableStateOf(false) }
    Link(L("How points work", "پوائنٹس کیسے ملتے ہیں"), { open = true })
    if (open) {
        RiseSheet(onDismiss = { open = false }) {
            TitleText(L("How points work", "پوائنٹس کیسے ملتے ہیں"))
            Spacer(Modifier.height(8.dp))
            Hairline()
            listOf(
                L("A fast kept", "روزہ") to GroupScore.FAST,
                L("A prayer on time", "وقت پر نماز") to GroupScore.PRAYER,
                L("A prayer in jamaat", "باجماعت نماز") to GroupScore.JAMAAT,
                L("A prayer prayed late", "قضا نماز") to GroupScore.LATE,
                L("Taraweeh", "تراویح") to GroupScore.TARAWEEH,
                L("Quran", "قرآن") to GroupScore.QURAN,
                L("Charity", "صدقہ") to GroupScore.CHARITY,
                L("Dhikr goal", "ذکر کا ہدف") to GroupScore.DHIKR,
                L("Mini challenge", "روزانہ چیلنج") to GroupScore.CHALLENGE,
            ).forEach { (label, pts) -> SheetRow(label, "+$pts") }
            Spacer(Modifier.height(12.dp))
            MutedText(
                L(
                    "Excused fasts and prayers (illness, travel, periods) score the same as kept ones, so a board never shows anyone's private reasons. Points are between you and Allah: log honestly.",
                    "عذر کے روزے اور نمازیں (بیماری، سفر، ایام) بھی اتنے ہی پوائنٹس دیتی ہیں، تاکہ بورڈ پر کسی کی ذاتی وجہ ظاہر نہ ہو۔ پوائنٹس آپ اور اللہ کے درمیان ہیں: ایمانداری سے درج کریں۔",
                ),
            )
            Link(L("Close", "بند کریں"), { open = false }, Modifier.align(Alignment.CenterHorizontally), chevron = false)
        }
    }
}

/** A compact label and value line for a sheet's table. */
@Composable
private fun SheetRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            BodyText(label, Modifier.weight(1f))
            BodyText(value, color = RiseColors.Dim)
        }
        Hairline()
    }
}

@Composable
private fun WhatIsShared() {
    Section(L("What the group sees", "گروپ کیا دیکھتا ہے"), top = 16.dp) {
        MutedText(
            L(
                "Your name, your points, your prayer streak and the number of fasts kept. Not your prayer times, not which day you missed or were excused, and nothing else from your phone.",
                "آپ کا نام، پوائنٹس، نماز کا تسلسل اور رکھے گئے روزوں کی تعداد۔ نہ نماز کے اوقات، نہ یہ کہ کون سا دن چھوٹا یا عذر تھا، اور فون کی کوئی اور چیز نہیں۔",
            ),
            Modifier.padding(top = 12.dp),
        )
    }
}

// =============================================================== the board

@Composable
fun GroupBoardScreen(code: String) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val scope = rememberCoroutineScope()
    val mine by Groups.mine.collectAsStateWithLifecycle()
    val hiddenAll by Groups.hidden.collectAsStateWithLifecycle()
    val hidden = hiddenAll[code] ?: emptySet()
    val ref = mine.firstOrNull { it.code == code }
    var me by remember { mutableStateOf<String?>(null) }
    var group by remember { mutableStateOf<Group?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<GroupProblem?>(null) }
    var span by rememberSaveable { mutableIntStateOf(if (Groups.beforeRamadan()) 1 else 0) }
    var selected by remember { mutableStateOf<Member?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }

    // Sign in first: a board read before that would be refused and look like we'd been removed.
    LaunchedEffect(code) {
        try {
            me = Groups.myUid()
            Groups.sync(force = true)
        } catch (e: GroupException) {
            if (me == null) {
                problem = e.problem
                loaded = true
            }
        }
    }
    DisposableEffect(code, me) {
        val b = Groups.backend
        val handle = if (me != null && b != null) {
            b.watch(
                code,
                { g -> group = g; problem = null; loaded = true },
                { e -> problem = e.problem; loaded = true },
            )
        } else null
        onDispose { handle?.close() }
    }

    val season = remember { Groups.season() }
    val week = remember { GroupScore.weekKey(Groups.today()) }
    val g = group
    val owner = g != null && g.owner == me
    val title = g?.name ?: ref?.name ?: L("Group", "گروپ")
    val gone = loaded && (problem == GroupProblem.DENIED || (problem == null && g == null))
    val invite = L("Invite people", "لوگوں کو دعوت دیں") to {
        ShareCards.shareText(
            ctx,
            if (lang == com.ramadanrise.app.core.Lang.UR) "رمضان رائز پر میرے گروپ \"$title\" میں شامل ہوں، تاکہ اس رمضان ہم ایک دوسرے کا حوصلہ بڑھائیں۔ ایپ میں سفر ← گروپ بنائیں یا شامل ہوں ← کوڈ سے شامل ہوں کھولیں اور یہ کوڈ لکھیں: $code"
            else "Join my group \"$title\" on Ramadan Rise, so we can keep each other going this Ramadan. In the app open Journey → Start or join a group → Join with a code, and enter: $code",
        )
    }

    PageFrame(title, action = if (gone) null else invite) {
        if (Groups.demo) item { DemoNote() }
        if (!gone) item { InviteCode(code) }
        item {
            Choices(listOf(0, 1), span, { if (it == 0) L("Ramadan $season", "رمضان $season") else L("This week", "یہ ہفتہ") }, { span = it })
        }
        when {
            !loaded -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = RiseColors.Tap) }
            }
            gone -> item {
                Column {
                    TitleText(L("You're not in this group any more", "آپ اب اس گروپ میں نہیں"))
                    Spacer(Modifier.height(4.dp))
                    MutedText(L("The group may have been deleted, or its owner removed you.", "ہو سکتا ہے گروپ حذف ہو گیا ہو، یا مالک نے آپ کو نکال دیا ہو۔"))
                    Link(L("Remove from my list", "میری فہرست سے ہٹائیں"), { Groups.gone(code); nav.pop() }, chevron = false)
                }
            }
            problem != null && g == null -> item { BodyText(problemText(problem!!)) }
            g != null -> {
                val people = g.members.filter { it.uid !in hidden || showHidden }
                val value: (Member) -> Int = { if (span == 0) it.pointsFor(season) else it.weekFor(week) }
                val ranked = people.sortedWith(compareByDescending<Member> { value(it) }.thenBy { it.name.lowercase() })
                item { Hairline() }
                items(ranked, key = { it.uid }) { m ->
                    val rank = 1 + ranked.count { value(it) > value(m) }
                    MemberRow(rank, m, value(m), isMe = m.uid == me, isOwner = m.uid == g.owner, season = season, onClick = { if (m.uid != me) selected = m })
                }
                item {
                    val n = g.members.count { it.uid in hidden }
                    Column(Modifier.fillMaxWidth()) {
                        MutedText(L("${g.members.size} of ${Groups.MAX_MEMBERS} people. Boards update when each person opens the app.", "${Groups.MAX_MEMBERS} میں سے ${g.members.size} افراد۔ بورڈ تب اپڈیٹ ہوتا ہے جب ہر شخص ایپ کھولے۔"))
                        if (n > 0) {
                            Link(
                                if (showHidden) L("Hide the $n you hid", "چھپائے گئے $n دوبارہ چھپائیں") else L("Show the $n you hid", "چھپائے گئے $n دکھائیں"),
                                { showHidden = !showHidden }, chevron = false,
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(top = 8.dp)) {
                PointsLink()
                if (!gone) {
                    Link(if (owner) L("Delete this group", "یہ گروپ حذف کریں") else L("Leave this group", "یہ گروپ چھوڑیں"), { confirmLeave = true })
                }
            }
        }
    }

    selected?.let { m ->
        MemberSheet(
            member = m,
            season = season,
            isOwner = owner,
            hidden = m.uid in hidden,
            onHide = { Groups.hide(code, m.uid); selected = null },
            onReport = { reason ->
                selected = null
                scope.launch {
                    try {
                        Groups.report(code, m, reason)
                        toast(ctx, L("Thank you. We'll review it. They're hidden from your board.", "شکریہ، ہم جائزہ لیں گے۔ وہ آپ کے بورڈ سے چھپا دیے گئے ہیں۔", Repo.settings.value.lang))
                    } catch (e: GroupException) {
                        toast(ctx, L("Couldn't send the report. Check your connection.", "رپورٹ نہیں بھیجی جا سکی۔ کنکشن چیک کریں۔", Repo.settings.value.lang))
                    }
                }
            },
            onRemove = {
                selected = null
                scope.launch {
                    try {
                        Groups.removeMember(code, m.uid)
                    } catch (e: GroupException) {
                        toast(ctx, L("Couldn't remove them. Check your connection.", "نہیں نکالا جا سکا۔ کنکشن چیک کریں۔", Repo.settings.value.lang))
                    }
                }
            },
            onDismiss = { selected = null },
        )
    }
    if (confirmLeave) {
        ConfirmSheet(
            title = if (owner) L("Delete this group?", "یہ گروپ حذف کریں؟") else L("Leave this group?", "یہ گروپ چھوڑیں؟"),
            body = if (owner) L("It's deleted for everyone in it. This can't be undone.", "یہ سب ممبران کے لیے حذف ہو جائے گا۔ یہ واپس نہیں ہو سکتا۔")
            else L("Your name and points are removed from its board. You can join again with the code.", "آپ کا نام اور پوائنٹس بورڈ سے ہٹ جائیں گے۔ کوڈ سے دوبارہ شامل ہو سکتے ہیں۔"),
            confirm = if (owner) L("Delete the group", "گروپ حذف کریں") else L("Leave the group", "گروپ چھوڑیں"),
            onConfirm = {
                confirmLeave = false
                scope.launch {
                    try {
                        if (owner) Groups.deleteGroup(code) else Groups.leave(code)
                        nav.pop()
                    } catch (e: GroupException) {
                        toast(ctx, L("That didn't work. Check your connection.", "یہ کام نہیں کیا۔ کنکشن چیک کریں۔", Repo.settings.value.lang))
                    }
                }
            },
            onDismiss = { confirmLeave = false },
        )
    }
}

private fun L(en: String, ur: String, lang: com.ramadanrise.app.core.Lang) = if (lang == com.ramadanrise.app.core.Lang.UR) ur else en

private fun toast(ctx: Context, text: String) = Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show()

/** The invite code, large, with a way to copy it. Sharing it is the page's main action. */
@Composable
private fun InviteCode(code: String) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        MutedText(L("Invite code", "دعوتی کوڈ"))
        Text(
            code.chunked(3).joinToString(" "),
            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 3.sp),
            color = RiseColors.Text,
            modifier = Modifier.semantics { contentDescription = code.toList().joinToString(" ") },
        )
        MutedText(L("Only people with this code can join.", "صرف اس کوڈ والے شامل ہو سکتے ہیں۔"))
        Link(L("Copy the code", "کوڈ کاپی کریں"), {
            ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Ramadan Rise group code", code))
            toast(ctx, L("Code copied", "کوڈ کاپی ہو گیا", Repo.settings.value.lang))
        }, chevron = false)
    }
}

/** One person on a board: rank, name, streak and fasts, points. Other people's rows open a sheet, so they carry a chevron. */
@Composable
private fun MemberRow(rank: Int, m: Member, value: Int, isMe: Boolean, isOwner: Boolean, season: Int, onClick: () -> Unit) {
    val streak = m.streak
    val fasts = m.fastsFor(season)
    val notes = buildList {
        if (isMe) add(L("You", "آپ"))
        if (isOwner) add(L("Started the group", "گروپ کے بانی"))
        add(if (streak > 0) L("$streak-day prayer streak", "نماز کا $streak دن کا تسلسل") else L("No prayer streak yet", "ابھی نماز کا تسلسل نہیں"))
        if (fasts > 0) add(L("$fasts fasts", "$fasts روزے"))
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(enabled = !isMe, role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$rank", color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(m.name.ifBlank { "—" }, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(notes.joinToString(" · "), color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Text(L("$value pts", "$value پوائنٹس"), color = if (isMe) RiseColors.Text else RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
            if (isMe) {
                Spacer(Modifier.width(28.dp))
            } else {
                Spacer(Modifier.width(10.dp))
                Chevron(size = 18.dp)
            }
        }
        Hairline()
    }
}

// ================================================================== sheets

/** The community rules, agreed once before starting or joining a group. */
@Composable
private fun GroupRulesSheet(onAgree: () -> Unit, onDismiss: () -> Unit) {
    RiseSheet(onDismiss) {
        TitleText(L("Before you join a group", "گروپ میں شامل ہونے سے پہلے"))
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                L("Groups are private. Only people with the invite code can join, up to 50.", "گروپ نجی ہیں۔ صرف دعوتی کوڈ والے شامل ہو سکتے ہیں، زیادہ سے زیادہ 50۔"),
                L("Members see your name, points, prayer streak and fasts kept. Never which days were excused.", "ممبران آپ کا نام، پوائنٹس، نماز کا تسلسل اور روزوں کی تعداد دیکھتے ہیں۔ یہ کبھی نہیں کہ کون سے دن عذر کے تھے۔"),
                L("Use your first name or a nickname. No offensive, hateful or sexual names, links or phone numbers.", "اپنا پہلا نام یا عرفی نام رکھیں۔ کوئی نازیبا، نفرت انگیز یا فحش نام، لنک یا فون نمبر نہیں۔"),
                L("You can hide or report anyone. Reported names are reviewed, and people who break these rules are removed.", "آپ کسی کو بھی چھپا یا رپورٹ کر سکتے ہیں۔ رپورٹ کیے گئے نام دیکھے جاتے ہیں، اور اصول توڑنے والوں کو نکال دیا جاتا ہے۔"),
                L("You can leave a group, or delete your group data, at any time.", "آپ جب چاہیں گروپ چھوڑ سکتے ہیں یا اپنا گروپ ڈیٹا حذف کر سکتے ہیں۔"),
            ).forEach { line -> BodyText(line) }
        }
        Spacer(Modifier.height(20.dp))
        RiseButton(L("I agree", "میں متفق ہوں"), onAgree)
        Link(L("Not now", "ابھی نہیں"), onDismiss, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), chevron = false)
    }
}

@Composable
private fun riseFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RiseColors.Tap,
    unfocusedBorderColor = RiseColors.Hairline2,
    focusedTextColor = RiseColors.Text,
    unfocusedTextColor = RiseColors.Text,
    cursorColor = RiseColors.Tap,
    focusedLabelColor = RiseColors.Tap,
    unfocusedLabelColor = RiseColors.Dim,
)

@Composable
private fun NameSheet(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    TextSheet(
        title = L("Your name on boards", "بورڈ پر آپ کا نام"),
        label = L("First name or nickname", "پہلا نام یا عرفی نام"),
        confirm = L("Save the name", "نام محفوظ کریں"),
        max = Groups.NAME_MAX,
        initial = current,
        onDone = onSave,
        onDismiss = onDismiss,
    )
}

/** One line of text, checked as it is typed so nobody's name reaches a board unchecked. */
@Composable
private fun TextSheet(title: String, label: String, confirm: String, max: Int, initial: String = "", onDone: (String) -> Unit, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    var text by remember { mutableStateOf(initial) }
    val problem = NameCheck.problem(text, max)
    RiseSheet(onDismiss) {
        TitleText(title)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(max + 5) },
            label = { Text(label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(12.dp),
            colors = riseFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (text.isNotBlank() && problem != null) {
            Spacer(Modifier.height(6.dp))
            BodyText(problem.get(lang))
        }
        Spacer(Modifier.height(20.dp))
        RiseButton(confirm, { onDone(text.trim().replace(Regex("\\s+"), " ")) }, enabled = problem == null)
        Link(L("Cancel", "منسوخ"), onDismiss, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), chevron = false)
    }
}

@Composable
private fun JoinSheet(onJoin: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var code by remember { mutableStateOf("") }
    val ok = Groups.isCode(code)
    RiseSheet(onDismiss) {
        TitleText(L("Join with a code", "کوڈ سے شامل ہوں"))
        Spacer(Modifier.height(4.dp))
        MutedText(L("Ask the person who started the group for its 6-letter code.", "گروپ بنانے والے سے 6 حرفی کوڈ لیں۔"))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = code,
            onValueChange = { code = Groups.normalise(it) },
            label = { Text(L("Invite code", "دعوتی کوڈ")) },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(letterSpacing = 3.sp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
            shape = RoundedCornerShape(12.dp),
            colors = riseFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        Link(L("Paste", "پیسٹ کریں"), {
            val clip = ctx.getSystemService(ClipboardManager::class.java)?.primaryClip
            val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
            // A pasted invite message holds the code at its end.
            val found = Regex("\\b[A-HJKMNP-Z2-9]{6}\\b").findAll(pasted).map { it.value }.lastOrNull()
            code = found ?: Groups.normalise(pasted)
        }, chevron = false)
        Spacer(Modifier.height(12.dp))
        RiseButton(L("Join the group", "گروپ میں شامل ہوں"), { onJoin(code) }, enabled = ok)
        Link(L("Cancel", "منسوخ"), onDismiss, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), chevron = false)
    }
}

@Composable
private fun MemberSheet(
    member: Member, season: Int, isOwner: Boolean, hidden: Boolean,
    onHide: () -> Unit, onReport: (String) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit,
) {
    var reporting by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    RiseSheet(onDismiss) {
        TitleText(member.name)
        MutedText(L("${member.pointsFor(season)} points · ${member.streak}-day streak", "${member.pointsFor(season)} پوائنٹس · ${member.streak} دن کا تسلسل"))
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                reporting -> {
                    BodyText(L("Why are you reporting this name?", "آپ یہ نام کیوں رپورٹ کر رہے ہیں؟"))
                    listOf(
                        "offensive" to L("Offensive or hateful", "نازیبا یا نفرت انگیز"),
                        "sexual" to L("Sexual", "فحش"),
                        "spam" to L("Spam or advertising", "اسپام یا اشتہار"),
                        "stranger" to L("I don't know this person", "میں اس شخص کو نہیں جانتا"),
                        "other" to L("Something else", "کچھ اور"),
                    ).forEach { (key, label) -> RiseButton(label, { onReport(key) }) }
                }
                removing -> {
                    BodyText(L("Remove ${member.name} from the group? They can join again only with the code.", "${member.name} کو گروپ سے نکالیں؟ وہ صرف کوڈ سے دوبارہ شامل ہو سکتے ہیں۔"))
                    RiseButton(L("Remove them", "نکال دیں"), onRemove)
                }
                else -> {
                    if (!hidden) RiseButton(L("Hide from my board", "میرے بورڈ سے چھپائیں"), onHide)
                    RiseButton(L("Report this name", "یہ نام رپورٹ کریں"), { reporting = true })
                    if (isOwner) RiseButton(L("Remove from the group", "گروپ سے نکالیں"), { removing = true })
                }
            }
        }
        Link(
            if (reporting || removing) L("Cancel", "منسوخ") else L("Close", "بند کریں"), onDismiss,
            Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), chevron = false,
        )
    }
}

@Composable
private fun ConfirmSheet(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    RiseSheet(onDismiss) {
        TitleText(title)
        Spacer(Modifier.height(8.dp))
        BodyText(body)
        Spacer(Modifier.height(20.dp))
        RiseButton(confirm, onConfirm)
        Link(L("Cancel", "منسوخ"), onDismiss, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), chevron = false)
    }
}
