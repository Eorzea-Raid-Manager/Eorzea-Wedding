package com.eorzeawedding.rsvp;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class RsvpDtos {

    private RsvpDtos() {
    }

    public record RsvpRequest(
            @NotBlank(message = "캐릭터명을 입력해 주세요.")
            @Size(max = 50, message = "캐릭터명은 50자 이하로 입력해 주세요.")
            String guestName,
            @Size(max = 30, message = "서버 이름이 너무 깁니다.") String world,
            @NotBlank(message = "참석 여부를 선택해 주세요.")
            @Pattern(regexp = "attending|declined|undecided", message = "참석 여부가 올바르지 않습니다.")
            String attendanceStatus,
            @Min(value = 0, message = "동행 인원이 올바르지 않습니다.")
            @Max(value = 10, message = "동행은 10명까지 적을 수 있습니다.")
            Integer companionCount,
            @Size(max = 500, message = "전달 사항은 500자 이하로 입력해 주세요.") String message) {
    }

    public record RsvpItem(Long id, String guestName, String world, String attendanceStatus,
                           int companionCount, String message, Instant createdAt) {

        static RsvpItem of(GuestResponse r) {
            return new RsvpItem(r.getId(), r.getGuestName(), r.getWorld(), r.getAttendanceStatus(),
                    r.getCompanionCount(), r.getMessage(), r.getCreatedAt());
        }
    }

    /** attendingHeadcount 는 참석한 사람 수에 동행 인원을 더한 값이다. */
    public record RsvpSummary(int attending, int attendingHeadcount, int declined, int undecided) {
    }

    public record RsvpList(RsvpSummary summary, List<RsvpItem> items) {
    }
}
