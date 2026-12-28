package backend.spring.melinkbackend.ai.dto;

// 할 일 제목. 베트남어가 없으면 vi는 null
public record TaskTitle(String ko, String vi) {
}
