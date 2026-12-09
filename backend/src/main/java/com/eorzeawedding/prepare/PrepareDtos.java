package com.eorzeawedding.prepare;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public final class PrepareDtos {

    private PrepareDtos() {
    }

    // ---- 체크리스트 ----

    public record ChecklistRequest(
            @NotBlank(message = "할 일을 입력해 주세요.")
            @Size(max = 100, message = "할 일은 100자 이하로 입력해 주세요.")
            String title,
            LocalDate dueDate) {
    }

    /** 보낸 칸만 바꾼다. 기한을 지우려면 clearDueDate 를 true 로 보낸다. */
    public record ChecklistPatch(
            @Size(max = 100, message = "할 일은 100자 이하로 입력해 주세요.") String title,
            LocalDate dueDate,
            Boolean clearDueDate,
            Boolean done) {
    }

    public record ChecklistItemResponse(Long id, String title, LocalDate dueDate, boolean done) {

        static ChecklistItemResponse of(ChecklistItem i) {
            return new ChecklistItemResponse(i.getId(), i.getTitle(), i.getDueDate(), i.getDoneAt() != null);
        }
    }
}
