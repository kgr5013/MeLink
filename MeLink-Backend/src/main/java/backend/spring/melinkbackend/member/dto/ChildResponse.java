package backend.spring.melinkbackend.member.dto;

public record ChildResponse(long childId, String childName, long schoolId, String schoolName, int grade) {}
