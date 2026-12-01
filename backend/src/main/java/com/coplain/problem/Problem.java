package com.coplain.problem;

import java.util.List;
import java.util.Objects;

public record Problem(long id, String title, String format, String difficulty, Details details) {

    public record Details(
            String description,
            List<String> constraints,
            String inputFormat,
            String outputFormat,
            List<Example> examples
    ) {
        public Details {
            if (description == null || description.isBlank()
                    || inputFormat == null || inputFormat.isBlank()
                    || outputFormat == null || outputFormat.isBlank()) {
                throw new IllegalArgumentException("문제 설명과 입출력 형식은 비어 있을 수 없습니다.");
            }
            constraints = List.copyOf(constraints);
            examples = List.copyOf(examples);
        }
    }

    public record Example(String input, String output) {
        public Example {
            Objects.requireNonNull(input, "예시 입력이 필요합니다.");
            Objects.requireNonNull(output, "예시 출력이 필요합니다.");
        }
    }
}
