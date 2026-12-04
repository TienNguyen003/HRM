package com.hrm.Service.job;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.hrm.Entity.job.Assessment;
import com.hrm.Entity.job.Disqualified;
import com.hrm.Entity.job.Requirements;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.repository.job.AssessmentRepository;
import com.hrm.repository.job.RequireRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CheckCVService {
    DisqualifiedService disqualifiedService;
    AssessmentRepository assessmentRepository;
    RequireRepository requireRepository;

    /** Giữ tương thích client cũ: tiêu chí do client truyền. */
    public List<Map<String, Object>> uploadCV(MultipartFile[] file, List<Map<String, String>> data) {
        return uploadCV(file, data, null, null);
    }

    /**
     * Nếu có assessmentId thì tiêu chí được ĐỌC TỪ DB (Assessment/Requirements),
     * không còn tin vào dữ liệu do client gửi lên.
     */
    public List<Map<String, Object>> uploadCV(MultipartFile[] file, List<Map<String, String>> data, Integer assessmentId) {
        return uploadCV(file, data, assessmentId, null);
    }

    public List<Map<String, Object>> uploadCV(MultipartFile[] file, List<Map<String, String>> data, Integer assessmentId, String positionId) {
        if (assessmentId == null && (data == null || data.isEmpty()))
            throw new AppException(ErrorCode.CV_SCORE_INVALID, "Cần truyền assessmentId hoặc danh sách tiêu chí");
        List<Map<String, String>> criteria = assessmentId == null ? data : criteriaFromAssessment(assessmentId);
        Assessment assessment = assessmentId == null ? null : assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new AppException(ErrorCode.CV_ASSESSMENT_NOT_FOUND));
        String effectivePositionId = (positionId != null && !positionId.isBlank()) ? positionId
                : (assessment == null ? null : assessment.getPositionId());
        try {
            List<Map<String, Object>> results = new ArrayList<>();

            for (MultipartFile files : file) {
                String content = extractContentFromPdf(files);
                String text = numberSections(content);

                Map<String, String> info = getInfo(content);

                Disqualified duplicate = disqualifiedService.findDuplicate(info.get("email"), info.get("phone"), effectivePositionId, assessmentId);
                if (duplicate != null) {
                    Map<String, Object> result = baseResult(files, info, assessmentId, effectivePositionId, assessment);
                    result.put("duplicate", true);
                    result.put("disqualifiedId", duplicate.getId());
                    result.put("recruitmentCandidateId", duplicate.getRecruitmentCandidateId());
                    result.put("linkFile", duplicate.getLinkFile());
                    result.put("status", duplicate.getStatus());
                    result.put("stage", duplicate.getStage());
                    result.put("requirements", "CV đã tồn tại trong hệ thống sàng lọc");
                    result.put("criteria", List.of());
                    results.add(result);
                    continue;
                }

                List<Map<String, String>> itemsWithRequireZero = new ArrayList<>();
                List<Map<String, Object>> criteriaDetails = new ArrayList<>();

                int flagRequireObli = 0;
                int flagRequireObliCount = 0;
                int flagTotal = 0;
                int flagCheck = 0;
                double totalScore = 0;
                double maxScore = 0;
                boolean mandatoryMissing = false;

                for (Map<String, String> item : criteria) {
                    int weight = parseInt(item.get("weight"), 1);
                    boolean mandatory = "1".equals(item.get("require"));
                    String keyword = item.get("value");
                    boolean contains = content.toLowerCase().contains(keyword.toLowerCase());
                    double score = contains ? weight : 0;
                    maxScore += weight;
                    totalScore += score;

                    Map<String, Object> detail = new LinkedHashMap<>();
                    detail.put("name", item.get("name"));
                    detail.put("keyword", keyword);
                    detail.put("mandatory", mandatory);
                    detail.put("weight", weight);
                    detail.put("matched", contains);
                    detail.put("score", score);
                    detail.put("message", String.format("Từ khóa \"%s\" %s", keyword, contains ? "xuất hiện" : "không xuất hiện"));

                    if (mandatory) {
                        flagRequireObli++;
                        if (contains) flagRequireObliCount++;
                        else mandatoryMissing = true;
                        criteriaDetails.add(detail);
                    } else {
                        itemsWithRequireZero.add(item);
                        criteriaDetails.add(detail);
                    }
                }

                if (!itemsWithRequireZero.isEmpty()) {
                    List<Map<String, String>> zeroRequirementResults = checkAgainstRequirements(content, text, itemsWithRequireZero);
                    Map<String, String> lastMessage = zeroRequirementResults.get(zeroRequirementResults.size() - 1);
                    flagTotal = lastMessage.get("flagTotal") != null ? Integer.parseInt(lastMessage.get("flagTotal")) : 0;
                    flagCheck = lastMessage.get("flagCheck") != null ? Integer.parseInt(lastMessage.get("flagCheck")) : 0;
                }

                int totalChecks = flagTotal + flagRequireObli;
                int passedChecks = flagCheck + flagRequireObliCount;
                boolean passed = !mandatoryMissing && (totalChecks == 0 || passedChecks > totalChecks / 2);
                int status = passed ? 1 : 2;
                int stage = passed ? 1 : 4;

                Disqualified disqualified = Disqualified.builder()
                        .dob(info.get("dob"))
                        .email(info.get("email"))
                        .phone(info.get("phone"))
                        .status(status)
                        .jobId(assessment == null ? null : assessment.getJobId())
                        .jobPostingId(assessment == null ? null : assessment.getJobId())
                        .assessmentId(assessmentId)
                        .positionId(effectivePositionId)
                        .stage(stage)
                        .build();
                Disqualified saved = disqualifiedService.createDisqualified(disqualified, files, files.getName());

                Map<String, Object> result = baseResult(files, info, assessmentId, effectivePositionId, assessment);
                result.put("duplicate", false);
                result.put("disqualifiedId", saved.getId());
                result.put("recruitmentCandidateId", saved.getRecruitmentCandidateId());
                result.put("linkFile", saved.getLinkFile());
                result.put("status", saved.getStatus());
                result.put("stage", saved.getStage());
                result.put("passed", passed);
                result.put("totalScore", totalScore);
                result.put("maxScore", maxScore);
                result.put("percentage", maxScore == 0 ? 0 : (int) Math.round(totalScore / maxScore * 100));
                result.put("criteria", criteriaDetails);
                // backward-compatible field
                result.put("requirements", criteriaDetails.stream()
                        .filter(d -> d.get("message") != null)
                        .map(d -> Map.of("message", String.valueOf(d.get("message"))))
                        .toList());

                results.add(result);
            }

            return results;
        } catch (IOException e) {
            throw new AppException(ErrorCode.HRM_INVALID_REQUEST, "Không thể đọc file CV: " + e.getMessage());
        }
    }

    private Map<String, Object> baseResult(MultipartFile file, Map<String, String> info, Integer assessmentId, String positionId, Assessment assessment) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fileName", file.getOriginalFilename());
        result.put("email", info.get("email"));
        result.put("phone", info.get("phone"));
        result.put("dob", info.get("dob"));
        result.put("assessmentId", assessmentId);
        result.put("positionId", positionId);
        result.put("jobPostingId", assessment == null ? null : assessment.getJobId());
        result.put("jobId", assessment == null ? null : assessment.getJobId());
        return result;
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return value == null ? defaultValue : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** Chuyển Requirements trong DB sang format tiêu chí mà logic lọc CV đang dùng. */
    private List<Map<String, String>> criteriaFromAssessment(int assessmentId) {
        List<Requirements> requirements = requireRepository.getByAssessmentId(assessmentId);
        if (requirements.isEmpty())
            throw new AppException(ErrorCode.CV_SCORE_INVALID, "Bộ tiêu chí chưa có tiêu chí con");
        return requirements.stream().map(r -> {
            Map<String, String> item = new HashMap<>();
            item.put("name", r.getTitle());
            item.put("value", r.getKeyword() == null || r.getKeyword().isBlank() ? r.getTitle() : r.getKeyword());
            item.put("require", r.isMandatory() ? "1" : "0");
            item.put("weight", String.valueOf(r.getWeight()));
            return item;
        }).toList();
    }

    private static String numberSections(String text) {
        String regex = "(?m)^[\\p{Lu} ]{2,}$";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(text);

        StringBuilder result = new StringBuilder();
        result.append("[");
        boolean firstEntry = true;

        while (matcher.find()) {
            String matchedText = matcher.group().trim();
            if (!matchedText.isEmpty()) {
                if (!firstEntry) {
                    result.append(", ");
                } else {
                    firstEntry = false;
                }
                result.append("{ \"name\": \"").append(matchedText).append("\" , \"value\": ").append(matcher.start()).append("}");
            }
        }

        result.append("]");
        return result.toString();
    }

    private String extractContentFromPdf(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper pdfStripper = new PDFTextStripper();
            return pdfStripper.getText(document);
        }
    }

    private List<Map<String, String>> checkAgainstRequirements(String content, String text, List<Map<String, String>> data) {
        Gson gson = new Gson();
        Type listType = new TypeToken<List<Map<String, Object>>>() {
        }.getType();

        // Phân tích cú pháp JSON để tạo mảng jsonArray
        List<Map<String, Object>> jsonArray = gson.fromJson(text, listType);

        // Sử dụng danh sách để giữ nguyên các mục trùng lặp
        List<Map<String, String>> keywordList = new ArrayList<>(data);

        List<Map<String, Object>> result = new ArrayList<>();

        for (int i = 0; i < jsonArray.size(); i++) {
            Map<String, Object> currentItem = jsonArray.get(i);
            String name = (String) currentItem.get("name");

            // Tìm kiếm tất cả các từ khóa phù hợp
            List<String> matchedKeywords = keywordList.stream().filter(item -> item.get("name").toLowerCase().contains(name.toLowerCase()) || name.toLowerCase().contains(item.get("name").toLowerCase())).map(item -> item.get("value").toString()).collect(Collectors.toList());

            // Nếu có từ khóa phù hợp, tạo mục cho từng từ khóa
            for (String keyword : matchedKeywords) {
                Map<String, Object> newItem = new HashMap<>(currentItem);
                newItem.put("keyword", keyword); // Lưu từng từ khóa tương ứng

                // Thêm nextValue nếu có
                if (i + 1 < jsonArray.size()) {
                    newItem.put("nextValue", jsonArray.get(i + 1).get("value"));
                }

                result.add(newItem);
            }
        }

        List<Map<String, String>> returnCheck = new ArrayList<>();
        if (result.isEmpty()) {
            Map<String, String> newItem = new HashMap<>();
            newItem.put("message", "Không có kết quả phù hợp");
            returnCheck.add(newItem);
            return returnCheck;
        }

        int flagCount = 0;
        for (Map<String, Object> item : result) {
            double start = (double) item.get("value");
            double end = item.get("nextValue") != null ? (double) item.get("nextValue") : content.length(); // Xử lý nextValue null
            if (end == 0) end = content.length();
            String keyword = (String) item.get("keyword");
            String name = (String) item.get("name");

            // Kiểm tra vị trí hợp lệ
            if (start < 0 || end > content.length()) {
                System.out.println("Vị trí không hợp lệ: " + start + ", " + end);
                continue;
            }

            // Kiểm tra sự xuất hiện của từ khóa
            String substring = content.substring((int) start, (int) end);
            boolean contains = substring.toLowerCase().contains(keyword.toLowerCase());
            String message = String.format("Từ khóa \"%s\" %s trong phần %s", keyword, contains ? "xuất hiện" : "không xuất hiện", name);
            if (contains) flagCount++;
            Map<String, String> newItem = new HashMap<>();
            newItem.put("message", message);

            returnCheck.add(newItem);
        }

        Map<String, String> newItem = new HashMap<>();
        newItem.put("flagCheck", String.valueOf(flagCount));
        newItem.put("flagTotal", String.valueOf(data.size()));
        returnCheck.add(newItem);

        return returnCheck;
    }

    private static Map<String, String> getInfo(String content) {
        String dobRegex = "\\d{2}/\\d{2}/\\d{4}";
        String emailRegex = "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}";
        String phoneRegex = "\\d{10,11}";

        Pattern emailPattern = Pattern.compile(emailRegex);
        Matcher emailMatcher = emailPattern.matcher(content);
        Pattern phonePattern = Pattern.compile(phoneRegex);
        Matcher phoneMatcher = phonePattern.matcher(content);
        Pattern dobPattern = Pattern.compile(dobRegex);
        Matcher dobMatcher = dobPattern.matcher(content);

        Map<String, String> newItem = new HashMap<>();

        // Kiểm tra và thêm ngày sinh (dob)
        if (dobMatcher.find()) {
            newItem.put("dob", dobMatcher.group());
        } else {
            newItem.put("dob", "Không tìm thấy ngày sinh");
        }

        // Kiểm tra và thêm email
        if (emailMatcher.find()) {
            newItem.put("email", emailMatcher.group());
        } else {
            newItem.put("email", "Không tìm thấy email");
        }

        // Kiểm tra và thêm số điện thoại
        if (phoneMatcher.find()) {
            newItem.put("phone", phoneMatcher.group());
        } else {
            newItem.put("phone", "Không tìm thấy số điện thoại");
        }

        return newItem;
    }
}
