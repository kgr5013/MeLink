package backend.spring.melinkbackend.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.spring.melinkbackend.ai.dto.LetterAnalysis;
import backend.spring.melinkbackend.ai.dto.LetterCategory;
import java.io.InputStream;
import java.time.LocalDate;

import backend.spring.melinkbackend.ai.dto.LetterSummary;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

@SpringBootTest
class AiLetterServiceGeminiTest {

    @Autowired
    private AiLetterService aiLetterService;

    @Test
    @DisplayName("TEST-LETTER-015 PDF 가정통신문에서 할 일·마감일·카테고리를 추출한다")
    void pdfAi() throws Exception {
        String text = readPdf("letters/digital-camp.pdf");
        String masked = maskPhoneNumbers(text);

        System.out.println("===== 가린 텍스트 =====\n" + masked);

        LetterAnalysis result = aiLetterService.analyze(masked, LocalDate.of(2026, 9, 28));

        System.out.println("===== 추출 결과 =====\n" + result);
        assertThat(result.category()).isEqualTo(LetterCategory.APPLICATION);
        assertThat(result.dueDate()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(result.tasks()).isNotEmpty();
        assertThat(result.tasksVi()).hasSameSizeAs(result.tasks());
    }

    @Test
    @DisplayName("TEST-LETTER-021 PDF 가정통신문을 한 문장으로 요약한다")
    void PDF_가정통신문을_요약한다() throws Exception {
        String masked = maskPhoneNumbers(readPdf("letters/digital-camp.pdf"));

        LetterSummary result = aiLetterService.summarize("2026 AI·SW 디지털새싹 집합형 캠프 신청 안내", masked);

        System.out.println("===== 제목 =====\n" + result.titleVi());
        System.out.println("===== 한 줄 요약 =====\n" + result.summaryKo() + "\n" + result.summaryVi());
        System.out.println("===== 정리문 (한국어) =====\n" + result.contentKo());
        System.out.println("===== 정리문 (베트남어) =====\n" + result.contentVi());
    }

    private String readPdf(String path) throws Exception {
        try (InputStream in = new ClassPathResource(path).getInputStream();
             PDDocument document = Loader.loadPDF(in.readAllBytes())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String maskPhoneNumbers(String text) {
        return text.replaceAll("\\d{2,3}-\\d{3,4}(-\\d{4})?", "[전화번호]");
    }
}