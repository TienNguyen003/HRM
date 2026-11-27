package com.hrm.Controller.timekeeping;

import com.hrm.Service.timekeeping.TimeService;
import com.hrm.dto.request.timekeeping.TimeKeepingRequest;
import com.hrm.dto.response.ApiResponse;
import com.hrm.dto.response.timekeeping.TimeKeepingRespone;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** @deprecated Dùng API chuẩn /api/hrm/*. Xem docs/API_DEPRECATION.md. */
@Deprecated
@RestController
@RequestMapping("${api.prefix}checks")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class TimeController {
    TimeService timeService;

    @PreAuthorize("@requiredPermission.checkPermission('ATTD_ADD')")
    @PostMapping
    ApiResponse<TimeKeepingRespone> create(@RequestBody @Valid TimeKeepingRequest request){
        return ApiResponse.<TimeKeepingRespone>builder()
                .result(timeService.createTime(request))
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('ATTD_VIEW')")
    @GetMapping
    ApiResponse<List<TimeKeepingRespone>> searchAll(@RequestParam int pageNumber,
                                                    @RequestParam(name = "name", required = false) String name,
                                                    @RequestParam(name = "day", required = false) String day,
                                                    @RequestParam(name = "office", required = false) String office,
                                                    @RequestParam(name = "department", required = false) String department,
                                                    @RequestParam(name = "id", required = false) Integer id){
        return ApiResponse.<List<TimeKeepingRespone>>builder()
                .result(timeService.getTimes(name, day, department, office, id, pageNumber, 30))
                .page(timeService.getPagination(name, day, department, office, id, pageNumber, 30))
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('ATTD_VIEW')")
    @GetMapping("/get")
    ApiResponse<List<TimeKeepingRespone>> getAll(){
        return ApiResponse.<List<TimeKeepingRespone>>builder()
                .result(timeService.getAll())
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('ATTD_VIEW')")
    @GetMapping("/time")
    ApiResponse<TimeKeepingRespone> getRole(@RequestParam int id){
        return ApiResponse.<TimeKeepingRespone>builder()
                .result(timeService.getTime(id))
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('ATTD_EDIT')")
    @PutMapping
    ApiResponse<TimeKeepingRespone> updateTimeKeeping(@RequestBody @Valid TimeKeepingRequest request, @RequestParam int id){
        return ApiResponse.<TimeKeepingRespone>builder()
                .result(timeService.updateTime(id, request))
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('ATTD_DELETE')")
    @DeleteMapping
    ApiResponse<String> delete(@RequestParam int id){
        timeService.deleteTime(id);
        return ApiResponse.<String>builder()
                .result("Role has been deleted")
                .build();
    }
}
