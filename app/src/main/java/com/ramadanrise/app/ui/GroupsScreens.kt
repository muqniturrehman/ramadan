package com.ramadanrise.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.GroupScore
import com.ramadanrise.app.core.NameCheck
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.data.Group
import com.ramadanrise.app.data.GroupException
import com.ramadanrise.app.data.GroupProblem
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Member
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import kotlinx.coroutines.launch

// ===================================================================== entry

/** The way in from Journey and More: shown only in builds where groups work. */
@Composable
fun GroupsEntryCard() {
    if (!Groups.available) return
    val nav = LocalNav.current
    val mine by Groups.mine.collectAsStateWithLifecycle()
    RiseCard(onClick = { nav.push(Page.GROUPS) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(RiseIcons.People)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(L("Groups", "گروپس"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
                Text(
                    if (mine.isEmpty()) L("Rise together: private boards with family and friends", "مل کر آگے بڑھیں: گھر والوں اور دوستوں کے ساتھ نجی بورڈ")
                    else L("${mine.size} ${if (mine.size == 1) "group" else "groups"} · see who's keeping up", "${mine.size} گروپ · دیکھیں کون آگے ہے"),
                    style = MaterialTheme.typography.bodySmall, color = RiseColors.Dim,
                )
            }
            Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Dim, modifier = Modifier.size(20.dp))
        }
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

    PageFrame(L("Groups", "گروپس")) {
        if (Groups.demo) item { DemoNote() }
        item {
            RiseCard(tone = Tone.Niche, padding = 18.dp) {
                Eyebrow(L("Rise together", "مل کر آگے بڑھیں"))
                Spacer(Modifier.height(6.dp))
                Text(L("Private groups for family and friends", "گھر والوں اور دوستوں کے لیے نجی گروپ"), style = MaterialTheme.typography.titleLarge, color = RiseColors.Text)
                Spacer(Modifier.height(6.dp))
                Text(
                    L(
                        "Keep each other going: a board of points and streaks. Only people with your invite code can join, and nobody sees which days were excused.",
                        "ایک دوسرے کا حوصلہ بڑھائیں: پوائنٹس اور تسلسل کا بورڈ۔ صرف دعوتی کوڈ والے شامل ہو سکتے ہیں، اور کسی کو پتا نہیں چلتا کہ کون سے دن عذر کے تھے۔",
                    ),
                    style = MaterialTheme.typography.bodyMedium, color = RiseColors.Dim,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldButton(L("Start a group", "گروپ بنائیں"), { begin(Step.CREATE) }, Modifier.weight(1f), enabled = !busy, icon = RiseIcons.Plus)
                    GhostButton(L("Join with a code", "کوڈ سے شامل ہوں"), { begin(Step.JOIN) }, Modifier.weight(1f))
                }
                if (busy) {
                    Spacer(Modifier.height(12.dp))
                    CircularProgressIndicator(color = RiseColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(22.dp).align(Alignment.CenterHorizontally))
                }
                error?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(problemText(it), color = RiseColors.Rose, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { SectionLabel(L("Your groups", "آپ کے گروپ")) }
        if (mine.isEmpty()) {
            item { Hint(L("You're not in a group yet. Start one and share the code, or ask someone for theirs.", "آپ ابھی کسی گروپ میں نہیں۔ گروپ بنا کر کوڈ بھیجیں، یا کسی سے ان کا کوڈ لیں۔")) }
        }
        items(mine, key = { it.code }) { ref ->
            RiseCard(onClick = { nav.open(Page.GROUP, ref.code) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(RiseIcons.People, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ref.name, style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            L("Code ${ref.code}", "کوڈ ${ref.code}") + if (ref.owned) L(" · you started it", " · آپ نے بنایا") else "",
                            style = MaterialTheme.typography.bodySmall, color = RiseColors.Dim,
                        )
                    }
                    Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Dim, modifier = Modifier.size(20.dp))
                }
            }
        }
        item {
            RiseCard {
                Text(L("Your name on boards", "بورڈ پر آپ کا نام"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        settings.displayName.ifBlank { L("Not set", "نام نہیں رکھا") },
                        style = MaterialTheme.typography.titleMedium, color = if (settings.displayName.isBlank()) RiseColors.Muted else RiseColors.Text,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { then = null; step = Step.NAME }) { Text(L("Change", "بدلیں"), color = RiseColors.Gold) }
                }
                Text(L("Your first name or a nickname. Also used on certificates.", "اپنا پہلا نام یا عرفی نام۔ اسناد پر بھی یہی لکھا جاتا ہے۔"), style = MaterialTheme.typography.bodySmall, color = RiseColors.Dim)
            }
        }
        item { PointsCard() }
        item { WhatIsShared() }
        item {
            GhostButton(L("Delete my group data", "میرا گروپ ڈیٹا حذف کریں"), { step = Step.DELETE_DATA }, Modifier.fillMaxWidth(), color = RiseColors.Rose, icon = RiseIcons.Trash)
        }
    }

    when (step) {
        Step.RULES -> GroupRulesDialog(
            onAgree = {
                Groups.agree()
                step = if (NameCheck.problem(settings.displayName, Groups.NAME_MAX) != null) Step.NAME else then
            },
            onDismiss = { step = null },
        )
        Step.NAME -> NameDialog(
            current = settings.displayName,
            onSave = { name ->
                Repo.updateSettings { it.copy(displayName = name) }
                step = then
                Groups.syncSoon()
            },
            onDismiss = { step = null },
        )
        Step.CREATE -> TextDialog(
            title = L("Start a group", "گروپ بنائیں"),
            label = L("Group name, e.g. Khan family", "گروپ کا نام، مثلاً خان فیملی"),
            confirm = L("Create", "بنائیں"),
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
        Step.JOIN -> JoinDialog(
            onJoin = { code ->
                step = null
                run {
                    val g = Groups.join(code)
                    nav.open(Page.GROUP, g.code)
                }
            },
            onDismiss = { step = null },
        )
        Step.DELETE_DATA -> ConfirmDialog(
            title = L("Delete your group data?", "اپنا گروپ ڈیٹا حذف کریں؟"),
            body = L(
                "This removes you from every group, deletes the groups you started for everyone, and deletes your anonymous group ID. Your prayers, fasts and badges on this phone stay.",
                "اس سے آپ ہر گروپ سے نکل جائیں گے، آپ کے بنائے گروپ سب کے لیے حذف ہو جائیں گے، اور آپ کی گمنام گروپ آئی ڈی حذف ہو جائے گی۔ اس فون پر آپ کی نمازیں، روزے اور بیجز محفوظ رہیں گے۔",
            ),
            confirm = L("Delete", "حذف کریں"),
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
    RiseCard(tone = Tone.Lit) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(RiseIcons.Flask, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                L(
                    "Demo: this test build isn't connected to a server yet. The groups and people here are made up, and nothing leaves your phone.",
                    "ڈیمو: یہ ٹیسٹ ورژن ابھی سرور سے منسلک نہیں۔ یہاں کے گروپ اور لوگ فرضی ہیں، اور کچھ بھی آپ کے فون سے باہر نہیں جاتا۔",
                ),
                style = MaterialTheme.typography.bodySmall, color = RiseColors.Text,
            )
        }
    }
}

/** How points are counted, so a board feels fair. */
@Composable
fun PointsCard() {
    var open by rememberSaveable { mutableStateOf(false) }
    RiseCard(onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("How points work", "پوائنٹس کیسے ملتے ہیں"), color = RiseColors.Gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(if (open) RiseIcons.Up else RiseIcons.Down, contentDescription = null, tint = RiseColors.Dim, modifier = Modifier.size(18.dp))
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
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
            ).forEach { (label, pts) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(label, color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("+$pts", color = RiseColors.Gold, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                L(
                    "Excused fasts and prayers (illness, travel, periods) score the same as kept ones, so a board never shows anyone's private reasons. Points are between you and Allah: log honestly.",
                    "عذر کے روزے اور نمازیں (بیماری، سفر، ایام) بھی اتنے ہی پوائنٹس دیتی ہیں، تاکہ بورڈ پر کسی کی ذاتی وجہ ظاہر نہ ہو۔ پوائنٹس آپ اور اللہ کے درمیان ہیں: ایمانداری سے درج کریں۔",
                ),
                color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun WhatIsShared() {
    RiseCard {
        Text(L("What the group sees", "گروپ کیا دیکھتا ہے"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            L(
                "Your name, your points, your prayer streak and the number of fasts kept. Not your prayer times, not which day you missed or were excused, and nothing else from your phone.",
                "آپ کا نام، پوائنٹس، نماز کا تسلسل اور رکھے گئے روزوں کی تعداد۔ نہ نماز کے اوقات، نہ یہ کہ کون سا دن چھوٹا یا عذر تھا، اور فون کی کوئی اور چیز نہیں۔",
            ),
            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
        )
    }
}

// =============================================================== the board

@Composable
fun GroupBoardScreen(code: String) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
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

    PageFrame(title) {
        if (Groups.demo) item { DemoNote() }
        item { InviteCard(code, title) }
        item {
            Choices(listOf(0, 1), span, { if (it == 0) L("Ramadan $season", "رمضان $season") else L("This week", "یہ ہفتہ") }, { span = it })
        }
        when {
            !loaded -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = RiseColors.Gold) }
            }
            problem == GroupProblem.DENIED || (problem == null && g == null) -> item {
                RiseCard {
                    Text(L("You're not in this group any more", "آپ اب اس گروپ میں نہیں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
                    Spacer(Modifier.height(4.dp))
                    Text(L("The group may have been deleted, or its owner removed you.", "ہو سکتا ہے گروپ حذف ہو گیا ہو، یا مالک نے آپ کو نکال دیا ہو۔"), style = MaterialTheme.typography.bodySmall, color = RiseColors.Dim)
                    Spacer(Modifier.height(10.dp))
                    GhostButton(L("Remove from my list", "میری فہرست سے ہٹائیں"), { Groups.gone(code); nav.pop() })
                }
            }
            problem != null && g == null -> item {
                RiseCard {
                    Text(problemText(problem!!), color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
                }
            }
            g != null -> {
                val people = g.members.filter { it.uid !in hidden || showHidden }
                val value: (Member) -> Int = { if (span == 0) it.pointsFor(season) else it.weekFor(week) }
                val ranked = people.sortedWith(compareByDescending<Member> { value(it) }.thenBy { it.name.lowercase() })
                items(ranked, key = { it.uid }) { m ->
                    val rank = 1 + ranked.count { value(it) > value(m) }
                    MemberRow(rank, m, value(m), isMe = m.uid == me, isOwner = m.uid == g.owner, season = season, onClick = { if (m.uid != me) selected = m })
                }
                item {
                    val n = g.members.count { it.uid in hidden }
                    Column(Modifier.fillMaxWidth()) {
                        Hint(L("${g.members.size} of ${Groups.MAX_MEMBERS} people. Boards update when each person opens the app.", "${Groups.MAX_MEMBERS} میں سے ${g.members.size} افراد۔ بورڈ تب اپڈیٹ ہوتا ہے جب ہر شخص ایپ کھولے۔"))
                        if (n > 0) {
                            TextButton(onClick = { showHidden = !showHidden }) {
                                Text(if (showHidden) L("Hide the $n you hid", "چھپائے گئے $n دوبارہ چھپائیں") else L("Show the $n you hid", "چھپائے گئے $n دکھائیں"), color = RiseColors.Gold)
                            }
                        }
                    }
                }
            }
        }
        item { PointsCard() }
        item {
            GhostButton(
                if (owner) L("Delete this group", "یہ گروپ حذف کریں") else L("Leave this group", "یہ گروپ چھوڑیں"),
                { confirmLeave = true }, Modifier.fillMaxWidth(), color = RiseColors.Rose,
            )
        }
    }

    selected?.let { m ->
        MemberDialog(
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
        ConfirmDialog(
            title = if (owner) L("Delete this group?", "یہ گروپ حذف کریں؟") else L("Leave this group?", "یہ گروپ چھوڑیں؟"),
            body = if (owner) L("It's deleted for everyone in it. This can't be undone.", "یہ سب ممبران کے لیے حذف ہو جائے گا۔ یہ واپس نہیں ہو سکتا۔")
            else L("Your name and points are removed from its board. You can join again with the code.", "آپ کا نام اور پوائنٹس بورڈ سے ہٹ جائیں گے۔ کوڈ سے دوبارہ شامل ہو سکتے ہیں۔"),
            confirm = if (owner) L("Delete", "حذف کریں") else L("Leave", "چھوڑیں"),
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

@Composable
private fun InviteCard(code: String, name: String) {
    val ctx = LocalContext.current
    val lang = LocalLang.current
    RiseCard(tone = Tone.Niche, padding = 18.dp) {
        Eyebrow(L("Invite code", "دعوتی کوڈ"), align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        Text(
            code.chunked(3).joinToString(" "),
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = HeadingFont, letterSpacing = 3.sp),
            color = RiseColors.Text, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = code.toList().joinToString(" ") },
        )
        Text(
            L("Only people with this code can join.", "صرف اس کوڈ والے شامل ہو سکتے ہیں۔"),
            style = MaterialTheme.typography.bodySmall, color = RiseColors.Dim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GoldButton(L("Invite", "دعوت دیں"), {
                ShareCards.shareText(
                    ctx,
                    if (lang == com.ramadanrise.app.core.Lang.UR) "رمضان رائز پر میرے گروپ \"$name\" میں شامل ہوں، تاکہ اس رمضان ہم ایک دوسرے کا حوصلہ بڑھائیں۔ ایپ میں سفر ← گروپس ← کوڈ سے شامل ہوں کھولیں اور یہ کوڈ لکھیں: $code"
                    else "Join my group \"$name\" on Ramadan Rise, so we can keep each other going this Ramadan. In the app open Journey → Groups → Join with a code, and enter: $code",
                )
            }, Modifier.weight(1f), icon = RiseIcons.Share)
            GhostButton(L("Copy code", "کوڈ کاپی کریں"), {
                ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Ramadan Rise group code", code))
            }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MemberRow(rank: Int, m: Member, value: Int, isMe: Boolean, isOwner: Boolean, season: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(3.dp)
    val streak = m.streak
    val fasts = m.fastsFor(season)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isMe) RiseColors.Gold.copy(alpha = 0.1f) else RiseColors.Card)
            .border(1.dp, if (isMe) RiseColors.Gold.copy(alpha = 0.6f) else RiseColors.Stroke, shape)
            .clickable(enabled = !isMe, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RankMark(rank)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    m.name.ifBlank { "—" }, style = MaterialTheme.typography.titleSmall, color = RiseColors.Text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                if (isMe) Tag(L("You", "آپ"))
                if (isOwner) Tag(L("Started it", "بانی"))
            }
            Text(
                (if (streak > 0) L("$streak-day prayer streak", "نماز کا $streak دن کا تسلسل") else L("No prayer streak yet", "ابھی نماز کا تسلسل نہیں")) +
                    if (fasts > 0) L(" · $fasts fasts", " · $fasts روزے") else "",
                style = MaterialTheme.typography.labelSmall, color = RiseColors.Dim, maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("$value", style = MaterialTheme.typography.titleLarge.copy(fontFamily = HeadingFont), color = RiseColors.Gold)
            Text(L("points", "پوائنٹس"), style = MaterialTheme.typography.labelSmall, color = RiseColors.Muted)
        }
    }
}

@Composable
private fun Tag(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = RiseColors.Gold,
        modifier = Modifier
            .padding(start = 6.dp)
            .border(1.dp, RiseColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** A rank in an eight-point star; the first three are gold, silver and bronze. */
@Composable
private fun RankMark(rank: Int) {
    val color: Color? = when (rank) {
        1 -> tierColor(Tier.GOLD)
        2 -> tierColor(Tier.SILVER)
        3 -> tierColor(Tier.BRONZE)
        else -> null
    }
    Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(38.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2 * 0.96f
            val star = starPath(c.x, c.y, r, r * 0.82f)
            drawPath(star, RiseColors.NightDeep)
            drawPath(star, color ?: RiseColors.Stroke, style = Stroke(if (color != null) 1.6.dp.toPx() else 1.dp.toPx()))
        }
        Text("$rank", style = MaterialTheme.typography.titleSmall.copy(fontFamily = HeadingFont), color = color ?: RiseColors.Dim)
    }
}

// ================================================================= dialogs

@Composable
private fun RiseDialog(title: String, onDismiss: () -> Unit, confirm: @Composable () -> Unit, dismiss: (@Composable () -> Unit)? = null, body: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RiseColors.Card,
        shape = RoundedCornerShape(4.dp),
        title = { Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleLarge) },
        text = body,
        confirmButton = confirm,
        dismissButton = dismiss,
    )
}

/** The community rules, agreed once before starting or joining a group. */
@Composable
private fun GroupRulesDialog(onAgree: () -> Unit, onDismiss: () -> Unit) {
    RiseDialog(
        L("Before you join a group", "گروپ میں شامل ہونے سے پہلے"),
        onDismiss,
        confirm = { TextButton(onClick = onAgree) { Text(L("I agree", "میں متفق ہوں"), color = RiseColors.Gold, fontWeight = FontWeight.Bold) } },
        dismiss = { TextButton(onClick = onDismiss) { Text(L("Not now", "ابھی نہیں"), color = RiseColors.Dim) } },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                L("Groups are private. Only people with the invite code can join, up to 50.", "گروپ نجی ہیں۔ صرف دعوتی کوڈ والے شامل ہو سکتے ہیں، زیادہ سے زیادہ 50۔"),
                L("Members see your name, points, prayer streak and fasts kept. Never which days were excused.", "ممبران آپ کا نام، پوائنٹس، نماز کا تسلسل اور روزوں کی تعداد دیکھتے ہیں۔ یہ کبھی نہیں کہ کون سے دن عذر کے تھے۔"),
                L("Use your first name or a nickname. No offensive, hateful or sexual names, links or phone numbers.", "اپنا پہلا نام یا عرفی نام رکھیں۔ کوئی نازیبا، نفرت انگیز یا فحش نام، لنک یا فون نمبر نہیں۔"),
                L("You can hide or report anyone. Reported names are reviewed, and people who break these rules are removed.", "آپ کسی کو بھی چھپا یا رپورٹ کر سکتے ہیں۔ رپورٹ کیے گئے نام دیکھے جاتے ہیں، اور اصول توڑنے والوں کو نکال دیا جاتا ہے۔"),
                L("You can leave a group, or delete your group data, at any time.", "آپ جب چاہیں گروپ چھوڑ سکتے ہیں یا اپنا گروپ ڈیٹا حذف کر سکتے ہیں۔"),
            ).forEach { line ->
                Row {
                    Canvas(Modifier.padding(top = 7.dp).size(7.dp)) { drawPath(diamondPath(Offset(size.width / 2, size.height / 2), size.width / 2), RiseColors.Ornament) }
                    Spacer(Modifier.width(10.dp))
                    Text(line, color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun riseFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RiseColors.Gold,
    unfocusedBorderColor = RiseColors.Stroke,
    focusedTextColor = RiseColors.Text,
    unfocusedTextColor = RiseColors.Text,
    cursorColor = RiseColors.Gold,
    focusedLabelColor = RiseColors.Gold,
    unfocusedLabelColor = RiseColors.Dim,
)

@Composable
private fun NameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    TextDialog(
        title = L("Your name on boards", "بورڈ پر آپ کا نام"),
        label = L("First name or nickname", "پہلا نام یا عرفی نام"),
        confirm = L("Save", "محفوظ کریں"),
        max = Groups.NAME_MAX,
        initial = current,
        onDone = onSave,
        onDismiss = onDismiss,
    )
}

/** One line of text, checked as it is typed so nobody's name reaches a board unchecked. */
@Composable
private fun TextDialog(title: String, label: String, confirm: String, max: Int, initial: String = "", onDone: (String) -> Unit, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    var text by remember { mutableStateOf(initial) }
    val problem = NameCheck.problem(text, max)
    RiseDialog(
        title, onDismiss,
        confirm = {
            TextButton(onClick = { onDone(text.trim().replace(Regex("\\s+"), " ")) }, enabled = problem == null) {
                Text(confirm, color = if (problem == null) RiseColors.Gold else RiseColors.Muted, fontWeight = FontWeight.Bold)
            }
        },
        dismiss = { TextButton(onClick = onDismiss) { Text(L("Cancel", "منسوخ"), color = RiseColors.Dim) } },
    ) {
        Column {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(max + 5) },
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(3.dp),
                colors = riseFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            if (text.isNotBlank() && problem != null) {
                Spacer(Modifier.height(6.dp))
                Text(problem.get(lang), color = RiseColors.Rose, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun JoinDialog(onJoin: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var code by remember { mutableStateOf("") }
    val ok = Groups.isCode(code)
    RiseDialog(
        L("Join with a code", "کوڈ سے شامل ہوں"), onDismiss,
        confirm = {
            TextButton(onClick = { onJoin(code) }, enabled = ok) {
                Text(L("Join", "شامل ہوں"), color = if (ok) RiseColors.Gold else RiseColors.Muted, fontWeight = FontWeight.Bold)
            }
        },
        dismiss = { TextButton(onClick = onDismiss) { Text(L("Cancel", "منسوخ"), color = RiseColors.Dim) } },
    ) {
        Column {
            Text(L("Ask the person who started the group for its 6-letter code.", "گروپ بنانے والے سے 6 حرفی کوڈ لیں۔"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { code = Groups.normalise(it) },
                label = { Text(L("Invite code", "دعوتی کوڈ")) },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = HeadingFont, letterSpacing = 3.sp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                shape = RoundedCornerShape(3.dp),
                colors = riseFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = {
                val clip = ctx.getSystemService(ClipboardManager::class.java)?.primaryClip
                val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                // A pasted invite message holds the code at its end.
                val found = Regex("\\b[A-HJKMNP-Z2-9]{6}\\b").findAll(pasted).map { it.value }.lastOrNull()
                code = found ?: Groups.normalise(pasted)
            }) { Text(L("Paste", "پیسٹ کریں"), color = RiseColors.Gold) }
        }
    }
}

@Composable
private fun MemberDialog(
    member: Member, season: Int, isOwner: Boolean, hidden: Boolean,
    onHide: () -> Unit, onReport: (String) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit,
) {
    var reporting by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    RiseDialog(
        member.name, onDismiss,
        confirm = { TextButton(onClick = onDismiss) { Text(L("Close", "بند کریں"), color = RiseColors.Gold) } },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                L("${member.pointsFor(season)} points · ${member.streak}-day streak", "${member.pointsFor(season)} پوائنٹس · ${member.streak} دن کا تسلسل"),
                color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium,
            )
            when {
                reporting -> {
                    Text(L("Why are you reporting this name?", "آپ یہ نام کیوں رپورٹ کر رہے ہیں؟"), color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
                    listOf(
                        "offensive" to L("Offensive or hateful", "نازیبا یا نفرت انگیز"),
                        "sexual" to L("Sexual", "فحش"),
                        "spam" to L("Spam or advertising", "اسپام یا اشتہار"),
                        "stranger" to L("I don't know this person", "میں اس شخص کو نہیں جانتا"),
                        "other" to L("Something else", "کچھ اور"),
                    ).forEach { (key, label) -> OptionRow(label) { onReport(key) } }
                }
                removing -> {
                    Text(L("Remove ${member.name} from the group? They can join again only with the code.", "${member.name} کو گروپ سے نکالیں؟ وہ صرف کوڈ سے دوبارہ شامل ہو سکتے ہیں۔"), color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
                    OptionRow(L("Remove", "نکالیں"), RiseColors.Rose, onRemove)
                }
                else -> {
                    if (!hidden) OptionRow(L("Hide from my board", "میرے بورڈ سے چھپائیں"), onClick = onHide)
                    OptionRow(L("Report this name", "یہ نام رپورٹ کریں"), RiseColors.Rose) { reporting = true }
                    if (isOwner) OptionRow(L("Remove from the group", "گروپ سے نکالیں"), RiseColors.Rose) { removing = true }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, color: Color = RiseColors.Text, onClick: () -> Unit) {
    Text(
        label,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(RiseColors.NightDeep)
            .border(1.dp, RiseColors.Stroke, RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    )
}

@Composable
private fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    RiseDialog(
        title, onDismiss,
        confirm = { TextButton(onClick = onConfirm) { Text(confirm, color = RiseColors.Rose, fontWeight = FontWeight.Bold) } },
        dismiss = { TextButton(onClick = onDismiss) { Text(L("Cancel", "منسوخ"), color = RiseColors.Dim) } },
    ) {
        Text(body, color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
    }
}
