package backend.spring.melinkbackend.notice.service;

import java.io.ByteArrayInputStream;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import kr.dogfoot.hwplib.object.HWPFile;
import kr.dogfoot.hwplib.object.bodytext.control.Control;
import kr.dogfoot.hwplib.object.bodytext.control.ControlAdditionalText;
import kr.dogfoot.hwplib.object.bodytext.control.ControlTable;
import kr.dogfoot.hwplib.object.bodytext.control.ControlType;
import kr.dogfoot.hwplib.object.bodytext.control.table.Cell;
import kr.dogfoot.hwplib.object.bodytext.control.table.Row;
import kr.dogfoot.hwplib.object.bodytext.paragraph.Paragraph;
import kr.dogfoot.hwplib.object.etc.HWPString;
import kr.dogfoot.hwplib.reader.HWPReader;
import kr.dogfoot.hwplib.tool.objectfinder.ControlFinder;
import kr.dogfoot.hwplib.tool.textextractor.TextExtractOption;
import kr.dogfoot.hwpxlib.object.HWPXFile;
import kr.dogfoot.hwpxlib.reader.HWPXReader;
import kr.dogfoot.hwpxlib.tool.textextractor.TextMarks;
import org.springframework.stereotype.Component;

// HWP·HWPX 파일에서 글자를 꺼낸다. 그림 속 글자는 꺼내지 못한다.
@Component
public class HwpTextExtractor {

    public String extract(byte[] data) {
        try {
            // 확장자가 실제 형식과 다른 경우가 있어 파일 앞부분으로 구분한다. HWPX는 ZIP 형식이다.
            String text = isZip(data) ? extractHwpx(data) : extractHwp(data);
            return text == null ? "" : normalize(text);
        } catch (Exception e) {
            throw new IllegalStateException("HWP 파일을 읽지 못했습니다.", e);
        }
    }

    private boolean isZip(byte[] data) {
        return data.length > 1 && data[0] == 'P' && data[1] == 'K';
    }

    private String extractHwp(byte[] data) throws Exception {
        HWPFile file = HWPReader.fromInputStream(new ByteArrayInputStream(data));
        for (Control table : findControls(file, ControlType.Table)) {
            separateCells((ControlTable) table);
        }

        TextExtractOption option = new TextExtractOption(
                kr.dogfoot.hwplib.tool.textextractor.TextExtractMethod.InsertControlTextBetweenParagraphText);
        option.setWithControlChar(true); // 탭과 줄바꿈
        option.setAppendEndingLF(true);  // 문단 끝 줄바꿈
        option.setInsertParaHead(true);  // 문단 번호
        String text = kr.dogfoot.hwplib.tool.textextractor.TextExtractor.extract(file, option);

        // hwplib은 덧말을 글자 대신 객체 주소(HWPString@1a2b)로 출력하므로 실제 글자로 바꾼다.
        for (Control control : findControls(file, ControlType.AdditionalText)) {
            ControlAdditionalText additionalText = (ControlAdditionalText) control;
            text = replaceWithText(text, additionalText.getHeader().getMainText());
            text = replaceWithText(text, additionalText.getHeader().getSubText());
        }
        return text;
    }

    private List<Control> findControls(HWPFile file, ControlType type) throws Exception {
        return ControlFinder.find(file, (control, paragraph, section) -> control.getType() == type);
    }

    // hwplib은 표의 칸을 구분 없이 이어 붙여 "1"과 "24시간"이 "124시간"이 된다. 칸과 행 사이에 구분자를 넣는다.
    private void separateCells(ControlTable table) throws UnsupportedEncodingException {
        for (Row row : table.getRowList()) {
            List<Cell> cells = row.getCellList();
            for (int i = 0; i < cells.size(); i++) {
                Paragraph[] paragraphs = cells.get(i).getParagraphList().getParagraphs();
                if (paragraphs.length == 0) {
                    continue;
                }
                Paragraph last = paragraphs[paragraphs.length - 1];
                if (last.getText() == null) {
                    last.createText();
                }
                last.getText().addString(i < cells.size() - 1 ? " | " : "\n");
            }
        }
    }

    private String replaceWithText(String text, HWPString value) {
        String actual = value.toUTF16LEString();
        return text.replace(value.toString(), actual == null ? "" : actual);
    }

    private String extractHwpx(byte[] data) throws Exception {
        // hwpxlib은 파일로만 읽을 수 있어 임시 파일을 쓰고 바로 지운다.
        Path tempFile = Files.createTempFile("notice-", ".hwpx");
        try {
            Files.write(tempFile, data);
            HWPXFile file = HWPXReader.fromFile(tempFile.toFile());
            TextMarks marks = new TextMarks()
                    .paraSeparatorAnd("\n")
                    .lineBreakAnd("\n")
                    .tabAnd("\t")
                    .tableStartAnd("\n")
                    .tableEndAnd("\n")
                    .tableRowSeparatorAnd("\n")
                    .tableCellSeparatorAnd(" | ");
            return kr.dogfoot.hwpxlib.tool.textextractor.TextExtractor.extract(
                    file,
                    kr.dogfoot.hwpxlib.tool.textextractor.TextExtractMethod.InsertControlTextBetweenParagraphText,
                    true,
                    marks);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private String normalize(String text) {
        // 제어 문자와 깨진 특수기호는 지운다.
        return text.replaceAll("[\\p{Cntrl}\\uFFFD&&[^\\r\\n\\t]]", "")
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replaceAll("[ \\t]+\\n", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .strip();
    }
}
