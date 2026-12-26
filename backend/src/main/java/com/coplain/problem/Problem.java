package com.coplain.problem;

import java.util.List;
import java.util.Objects;

public record Problem(long id, String title, Format format, Difficulty difficulty, Details details) {

    public enum Format {
        ALGORITHM, ASSIGNMENT
    }

    public enum Difficulty {
        BASIC, STANDARD
    }

    public Problem {
        Objects.requireNonNull(format, "문제 형식이 필요합니다. ID " + id);
        Objects.requireNonNull(difficulty, "문제 난이도가 필요합니다. ID " + id);
        Objects.requireNonNull(details, "문제 상세 정보가 필요합니다. ID " + id);
    }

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
