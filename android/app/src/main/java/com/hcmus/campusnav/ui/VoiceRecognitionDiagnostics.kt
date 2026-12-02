package com.hcmus.campusnav.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hcmus.campusnav.navigation.PoiSummary

@Composable
internal fun VoiceRecognitionDiagnostics(candidates: List<String>, pois: List<PoiSummary>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Kết quả Android trả về", style = MaterialTheme.typography.titleMedium)
        if (candidates.isEmpty()) {
            Text("Chạm micro để thử. Android có thể trả về từ một đến nhiều cách nghe được.")
        } else {
            candidates.forEachIndexed { index, candidate ->
                Text("${index + 1}. $candidate")
                Text("Chuẩn hóa: ${VietnameseTextMatcher.normalize(candidate)}")
                Text("Khớp riêng: ${matchDescription(VoiceRecognitionMatcher.matchCandidates(listOf(candidate), pois))}")
            }
            Text(
                "Kết quả xét chung: ${matchDescription(VoiceRecognitionMatcher.matchCandidates(candidates, pois))}",
                color = MaterialTheme.voicePalette.Accent,
            )
        }
        Text("Chỉ hiển thị các phương án thực tế dịch vụ nhận diện trả về, tối đa 5 phương án.")
    }
}

private fun matchDescription(result: VoiceMatchResult): String = when (result) {
    is VoiceMatchResult.Matched -> result.poi.nameVi
    is VoiceMatchResult.Ambiguous -> result.candidates.joinToString(", ") { it.nameVi }
    is VoiceMatchResult.ConflictsWithOtherEndpoint -> "Trùng điểm đã chọn"
    VoiceMatchResult.EmptySpeech -> "Chưa nghe được lời nói"
    VoiceMatchResult.NoMatchingPoi -> "Chưa khớp địa điểm"
}
