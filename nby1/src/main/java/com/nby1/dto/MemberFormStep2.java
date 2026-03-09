package com.nby1.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@Getter
@Setter
@NoArgsConstructor
public class MemberFormStep2 {

    @NotBlank(message = "이름은 필수입니다.")
    private String name;

    @NotBlank(message = "성별은 필수입니다.")
    private String gender;

    @NotBlank(message = "학번은 필수입니다.")
    private String studentNumber;

    @NotBlank(message = "학과는 필수입니다.")
    private String department;
}
