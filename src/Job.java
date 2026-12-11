/**
 * [생존자 직업]
 * 이번 제출 버전은 GENERAL 하나만 사용한다.
 * 확장 시 직업을 추가하고, 시설과 직업이 일치하는지 검사하는 규칙을 넣는다.
 */

public enum Job {
    GENERAL("일반");

    private final String label;

    /** 직업 생성 - @param label 화면 표시용 이름 */
    Job(String label) {
        this.label = label;
    }

    /** 화면 표시용 이름 */
    public String getLabel() {
        return label;
    }
}