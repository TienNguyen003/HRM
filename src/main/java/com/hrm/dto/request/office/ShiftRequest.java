package com.hrm.dto.request.office;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.sql.Time;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ShiftRequest {
    @NotNull(message = "Giờ bắt đầu không được để trống")
    Time start;

    @NotNull(message = "Giờ kết thúc không được để trống")
    Time end;

    @NotBlank(message = "Ngày làm việc không được để trống")
    String workingDay;
}
