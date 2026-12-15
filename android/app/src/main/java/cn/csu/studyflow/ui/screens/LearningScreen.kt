package cn.csu.studyflow.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cn.csu.studyflow.data.local.CorrectionState
import cn.csu.studyflow.data.model.PlanItem
import cn.csu.studyflow.data.model.Scene
import cn.csu.studyflow.ui.components.TagChip

private val learningTabs = listOf("courses" to "课程", "plan" to "计划", "final-review" to "期末复习", "assignment" to "作业")

/** 学习主路径：课程与计划是一级 Tab，章节导航是课程的二级详情。 */
@Composable
fun LearningScreen(
    scene: Scene,
    sub: String,
    wide: Boolean,
    corrections: CorrectionState,
    onSubChange: (String) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sub == "chapters") {
        Column(modifier = modifier.fillMaxSize()) {
            OutlinedButton(
                onClick = { onSubChange("courses") },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(min = 48.dp),
            ) {
                Text("返回课程")
            }
            ChapterNavScreen(scene = scene, wide = wide, corrections = corrections)
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        val selectedTab = learningTabs.indexOfFirst { it.first == sub }.coerceAtLeast(0)
        TabRow(selectedTabIndex = selectedTab) {
            learningTabs.forEach { (key, label) ->
                Tab(
                    selected = sub == key,
                    onClick = { onSubChange(key) },
                    text = { Text(label) },
                )
            }
        }
        when (sub) {
            "plan" -> LearningPlan(scene = scene, onOpenSearch = onOpenSearch)
            "final-review" -> FinalReviewScreen(courseName = scene.courseName)
            "assignment" -> AssignmentModeScreen(scene = scene)
            else -> LearningCourses(
                scene = scene,
                onOpenChapters = { onSubChange("chapters") },
                onOpenSearch = onOpenSearch,
            )
        }
    }
}

@Composable
private fun LearningCourses(
    scene: Scene,
    onOpenChapters: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val chapters = (scene.chapterNames + scene.points.map { it.chapter }).distinct()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "course:overview") {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = scene.courseName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "课程概览 · ${chapters.size} 个章节 · ${scene.points.size} 个知识点 · ${scene.documents.size} 份资料",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (chapters.isEmpty()) {
            item(key = "course:empty") {
                LearningEmptyState(
                    title = "还没有章节内容",
                    detail = "可以先查找当前课程的本地资料与知识点。",
                    actionLabel = "查找学习资料",
                    onAction = onOpenSearch,
                )
            }
        } else {
            item(key = "course:chapter-heading") {
                Text("章节列表", style = MaterialTheme.typography.titleMedium)
            }
            itemsIndexed(
                items = chapters,
                key = { index, chapter -> "chapter:$chapter:$index" },
            ) { index, chapter ->
                val chapterPoints = scene.points.filter { it.chapter == chapter }
                val mastered = chapterPoints.count { it.mastered }
                Card(
                    onClick = onOpenChapters,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 72.dp)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "第 ${index + 1} 章 · $chapter",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${chapterPoints.size} 个知识点 · 已掌握 $mastered 个",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "查看章节",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LearningPlan(scene: Scene, onOpenSearch: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "plan:template-note") {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("计划模板（本地静态）", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "以下内容直接来自当前课程的计划数据，不是个性化 AI 生成结果。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (scene.plan.isEmpty()) {
            item(key = "plan:empty") {
                LearningEmptyState(
                    title = "当前没有计划",
                    detail = "先查找本地学习内容，再按课程资料安排复习。",
                    actionLabel = "去查找学习内容",
                    onAction = onOpenSearch,
                )
            }
        } else {
            items(scene.plan, key = { "plan:${it.title}" }) { plan ->
                LearningPlanCard(plan)
            }
        }
    }
}

@Composable
private fun LearningPlanCard(plan: PlanItem) {
    val progress = plan.progress.coerceIn(0f, 1f)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                TagChip("截止 ${plan.due}")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = plan.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "已完成 ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun LearningEmptyState(
    title: String,
    detail: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(actionLabel)
            }
        }
    }
}
