/**
 * [생존자 직업]
 * GENERAL : 일반 주민. 어느 시설에서나 기본 생산량.
 * FARMER  : 농부. 농장에 배치되면 생산량 2배.
 * PURIFIER: 정수공. 정수기에 배치되면 생산량 2배.
 */

public enum Job {
    GENERAL("일반"),
    FARMER("농부"),
    PURIFIER("정수공");

    private final String label;

    Job(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}