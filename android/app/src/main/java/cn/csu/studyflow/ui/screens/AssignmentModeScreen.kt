package cn.csu.studyflow.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cn.csu.studyflow.data.model.Scene
import cn.csu.studyflow.ui.components.SectionCard
import cn.csu.studyflow.ui.components.TagChip

/**
 * 作业指导 · 四级作业模式 A–D 切换 UI（S6 · 周计划表 B 行）
 *
 * 模式口径（《产品功能规格》§3，勿改）：
 *  A 独立模式：只做题意澄清，不给思路
 *  B 框架模式：解题框架 + 知识点提示，不写关键步骤
 *  C 分步脚手架：逐步提示，每步让学生先填
 *  D 答案复盘模式：直接给答案——仅「连续失败/自评薄弱/诊断触发」时开放，
 *    且强制复盘闭环（为什么错→关键考点→同类题→错题本记录，防抄答案红线）
 *
 * 本轮为壳：题目与提示均为演示样例（本地），规则引擎由 A 落地后接真实内容。
 */
@Composable
fun AssignmentModeScreen(scene: Scene) {
    var mode by rememberSaveable { mutableStateOf("A") }
    val demoQuestion = scene.questions.firstOrNull()
    val qText = demoQuestion?.stem ?: "（无演示题目）"

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "作业指导 · 四级模式",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "A 独立（只澄清题意）· B 框架（给框架不给关键步骤）· C 分步（每步先填后看）· D 答案复盘（触发条件开放 + 强制复盘闭环）",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "A" to "A 独立",
                    "B" to "B 框架",
                    "C" to "C 分步",
                    "D" to "D 答案复盘",
                ).forEach { (id, label) ->
                    FilterChip(selected = mode == id, onClick = { mode = id }, label = { Text(label) })
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("演示题（样例）", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(qText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    if (demoQuestion != null) {
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagChip("题型 ${demoQuestion.qtype}")
                            TagChip("难度 ${demoQuestion.difficulty}")
                            TagChip("来源 ${demoQuestion.source}")
                        }
                    }
                }
            }
        }
        item {
            when (mode) {
                "A" -> ModeAPanel()
                "B" -> ModeBPanel()
                "C" -> ModeCPanel()
                "D" -> ModeDPanel()
            }
        }
    }
}

/** A 独立模式：只做题意澄清，不给思路 */
@Composable
private fun ModeAPanel() {
    var clarified by remember { mutableStateOf(false) }
    SectionCard(title = "A 独立模式 · 只做题意澄清") {
        if (!clarified) {
            OutlinedButton(onClick = { clarified = true }) { Text("请求题意澄清") }
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("题意澄清（演示样例）", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text("本题要求比较两种手法并各举一例作答；先明确「区别」的两层含义，再组织例证。",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text("按 A 模式口径：不提供解题思路，请独立完成。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** B 框架模式：框架 + 知识点提示，不写关键步骤 */
@Composable
private fun ModeBPanel() {
    SectionCard(title = "B 框架模式 · 给框架不给关键步骤") {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("解题框架（演示样例）", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text("① 概念界定 ② 逐点比较 ③ 例证支撑 ④ 结论收束", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip("知识点提示 · 赋比兴手法")
                    TagChip("回看溯源 ▸ 教材 P.18")
                }
            }
        }
        Text("关键步骤由你填写，AI 不代写。", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** C 分步脚手架：逐步提示，每步先填后看 */
@Composable
private fun ModeCPanel() {
    val steps = listOf(
        "第 1 步" to "先写出两种手法的定义",
        "第 2 步" to "再各举一个例子并说明依据",
        "第 3 步" to "最后总结二者触发机制的不同",
    )
    SectionCard(title = "C 分步脚手架 · 每步先填后看") {
        steps.forEachIndexed { i, (title, hint) ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("$title · $hint", style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = "",
                        onValueChange = {},
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("先填你的答案") },
                        placeholder = { Text("填写后 AI 才给出下一步提示（演示壳，暂不校验）") },
                    )
                    Spacer(Modifier.height(6.dp))
                    if (i == 0) {
                        OutlinedButton(onClick = {}) { Text("查看提示（占位）") }
                    }
                }
            }
        }
    }
}

/** D 答案复盘模式：触发条件开放 + 强制复盘闭环（防抄答案红线） */
@Composable
private fun ModeDPanel() {
    val triggers = remember { mutableStateListOf<String>() }
    val reviewDone = remember { mutableStateListOf<String>() }
    var showAnswer by remember { mutableStateOf(false) }
    val conditions = listOf(
        "连续失败" to "学生连续尝试失败",
        "自评薄弱" to "学生自评基础薄弱",
        "诊断触发" to "诊断环节触发",
    )
    val open = triggers.isNotEmpty()
    val reviewSteps = listOf("为什么错", "关键考点", "同类题", "错题本记录")

    SectionCard(title = "D 答案复盘模式 · 触发条件开放 + 强制复盘") {
        Text("D 模式仅在满足以下至少一项触发条件时开放（防抄答案）：",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        conditions.forEach { (id, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = id in triggers,
                    onCheckedChange = { c -> if (c) triggers.add(id) else triggers.remove(id) },
                )
                Text(label, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(6.dp))
        if (!open) {
            TagChip("未满足触发条件，答案不可见", Color(0xFFF7D8D8))
        } else {
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Button(
                onClick = { showAnswer = true },
                enabled = !showAnswer,
            ) { Text(if (showAnswer) "答案已展示" else "直接给答案") }
            if (showAnswer) {
                Spacer(Modifier.height(8.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("参考答案（演示样例）", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text("赋＝铺陈直叙；比＝以彼物比此物；兴＝先言他物以引起所咏之辞。例证略（样例）。",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("强制复盘闭环（完成后本题才算结束）",
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                reviewSteps.forEach { step ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = step in reviewDone,
                            onCheckedChange = { c ->
                                if (c) reviewDone.add(step) else reviewDone.remove(step)
                            },
                        )
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (reviewDone.size == reviewSteps.size) {
                    TagChip("✓ 已记入错题本（本地）", Color(0xFFD7EFD7))
                } else {
                    Text("完成 4 步复盘后自动记入错题本（本地）。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
