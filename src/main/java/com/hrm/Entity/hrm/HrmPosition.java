package com.hrm.Entity.hrm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/** Vị trí tuyển dụng. Cùng bảng dùng cho Dashboard (/recruitment) và Career Portal (/api/public). */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "hrm_position", indexes = {
        @Index(name = "idx_hrm_position_status", columnList = "status"),
        @Index(name = "idx_hrm_position_dept", columnList = "department"),
        @Index(name = "idx_hrm_position_slug", columnList = "slug")
})
public class HrmPosition {
    @Id
    @Column(length = 40)
    private String id;
    private String title;
    private String department;
    private String location;
    private String type;
    private String status;
    private int candidates;
    private String created;
    @Column(name = "posted_date")
    private String postedDate;
    private int openings;
    @Column(length = 1000)
    private String description;

    /** SEO slug dùng bởi Career Portal. Sinh từ title khi chưa có. */
    @Column(length = 255)
    private String slug;

    /** Chỉ những job published=true mới hiển thị công khai. Mặc định true cho job mới. */
    @Column(name = "is_published")
    private Boolean published = true;

    /** Job nổi bật trên trang chủ. */
    @Column(name = "is_featured")
    private Boolean featured = false;

    /** Hạn nộp hồ sơ (ISO yyyy-MM-dd). Null/deadline quá khứ => đóng với visitor. */
    @Column(length = 20)
    private String deadline;

    @Column(length = 255)
    private String salary;

    @Column(length = 120)
    private String experience;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private List<String> responsibilities = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private List<String> requirements = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private List<String> benefits = new ArrayList<>();
}
