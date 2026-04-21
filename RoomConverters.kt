package com.thesystem.core.data.local.database

import androidx.room.TypeConverter
import com.thesystem.core.data.local.entities.*

class RoomConverters {
    @TypeConverter fun toHunterRank(v: String) = HunterRank.valueOf(v)
    @TypeConverter fun fromHunterRank(v: HunterRank) = v.name

    @TypeConverter fun toProfileTheme(v: String) = ProfileTheme.valueOf(v)
    @TypeConverter fun fromProfileTheme(v: ProfileTheme) = v.name

    @TypeConverter fun toQuestType(v: String) = QuestType.valueOf(v)
    @TypeConverter fun fromQuestType(v: QuestType) = v.name

    @TypeConverter fun toQuestSeverity(v: String) = QuestSeverity.valueOf(v)
    @TypeConverter fun fromQuestSeverity(v: QuestSeverity) = v.name

    @TypeConverter fun toQuestStatus(v: String) = QuestStatus.valueOf(v)
    @TypeConverter fun fromQuestStatus(v: QuestStatus) = v.name

    @TypeConverter fun toVerificationMethod(v: String) = VerificationMethod.valueOf(v)
    @TypeConverter fun fromVerificationMethod(v: VerificationMethod) = v.name

    @TypeConverter fun toVerificationStatus(v: String) = VerificationStatus.valueOf(v)
    @TypeConverter fun fromVerificationStatus(v: VerificationStatus) = v.name

    @TypeConverter fun toPenaltyType(v: String) = PenaltyType.valueOf(v)
    @TypeConverter fun fromPenaltyType(v: PenaltyType) = v.name

    @TypeConverter fun toSessionSource(v: String) = SessionSource.valueOf(v)
    @TypeConverter fun fromSessionSource(v: SessionSource) = v.name

    @TypeConverter fun toSkillTrackType(v: String) = SkillTrackType.valueOf(v)
    @TypeConverter fun fromSkillTrackType(v: SkillTrackType) = v.name

    @TypeConverter fun toNotificationType(v: String) = NotificationType.valueOf(v)
    @TypeConverter fun fromNotificationType(v: NotificationType) = v.name

    @TypeConverter fun toSyncOperation(v: String) = SyncOperation.valueOf(v)
    @TypeConverter fun fromSyncOperation(v: SyncOperation) = v.name

    @TypeConverter fun toSyncStatus(v: String) = SyncStatus.valueOf(v)
    @TypeConverter fun fromSyncStatus(v: SyncStatus) = v.name
}
