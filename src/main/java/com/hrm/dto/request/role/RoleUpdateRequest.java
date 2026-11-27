package com.hrm.dto.request.role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RoleUpdateRequest {
    @NotBlank(message = "Mô tả không được để trống")
    String des;

    @NotEmpty(message = "Phải có ít nhất một quyền")
    Set<String> permissions;
}
