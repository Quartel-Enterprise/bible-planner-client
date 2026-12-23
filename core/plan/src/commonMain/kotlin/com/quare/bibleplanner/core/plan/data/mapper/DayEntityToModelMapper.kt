package com.quare.bibleplanner.core.plan.data.mapper

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.provider.room.entity.DayEntity

internal class DayEntityToModelMapper {
    fun map(
        entity: DayEntity?,
        dayModel: DayModel,
    ): DayModel {
        if (entity == null) {
            return dayModel.copy(
                isRead = false,
                readTimestamp = null,
                notes = null,
            )
        }

        return dayModel.copy(
            isRead = entity.isRead,
            readTimestamp = entity.readTimestamp,
            notes = entity.notes,
        )
    }
}
