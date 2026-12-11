/**
 * [생존자]
 * 포함 정보 - id, 이름, 체력, 직업
 * 어느 시설에 배치됐는지는 Facility의 작업자 목록에서 관리한다.
 */

public class People {

    public static final int MAX_HP = 100;

    private final int id;               // 생존자 고유 아이디
    private final String name;          // 생존자 이름
    private int hp;                     // 생존자 체력 (0~100)
    private Job job;                    // 생존자 직업 (현재는 GENERAL 하나만 사용)

    /** 새로 영입한 생존자: 체력 100, 직업 GENERAL */
    public People(int id, String name) {
        this(id, name, MAX_HP, Job.GENERAL);
    }

    /** 불러오기 등에서 저장된 값으로 만들 때 사용 */
    public People(int id, String name, int hp, Job job) {
        this.id = id;
        this.name = name;
        this.hp = clamp(hp);
        this.job = job;
    }

    /** 생존자 고유 아이디를 반환한다. */
    public int getId() {
        return id;
    }

    /** 생존자 이름을 반환한다. */
    public String getName() {
        return name;
    }

    /** 생존자 체력을 반환한다. */
    public int getHp() {
        return hp;
    }

    /** 생존자 직업을 반환한다. */
    public Job getJob() {
        return job;
    }

    /** 체력을 delta만큼 바꾼다. */
    public void changeHp(int delta) {
        hp = clamp(hp + delta);             // 체력은 0~100 사이 값을 벗어나지 않도록 한다.
    }

    /** 생존자가 죽었는지 확인한다. */
    public boolean isDead() {
        return hp <= 0;                     // 체력이 0 이하이면 사망
    }

    /** clamp: 체력은 0~100 사이 값으로 제한 */
    private static int clamp(int value) {
        return Math.max(0, Math.min(MAX_HP, value));
    }
    
    /** 생존자 정보를 문자열로 반환한다. */
    @Override
    public String toString() {
        return id + ". " + name + " (체력 " + hp + ", " + job.getLabel() + ")";
    }
}