import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * [시설]
 * 모든 시설의 공통 부모(추상 클래스).
 * 시설은 스스로 생산하지 않고, 배치된 작업자의 체력에 비례해 생산한다.
 * 어떤 자원을 만드는지는 하위 클래스가 produce()로 정한다 (다형성).
 */

public abstract class Facility {

    /** 시설 하나에 배치할 수 있는 최대 인원 (확장 시 3) */
    public static final int MAX_WORKERS = 1;

    /** 체력 100인 작업자 1명의 하루 생산량 */
    protected static final int BASE_OUTPUT = 6;

    private final int id;
    private final ArrayList<People> workers = new ArrayList<>();

    protected Facility(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    /** 바깥에서 목록을 직접 고치지 못하도록 읽기 전용으로 돌려준다. */
    public List<People> getWorkers() {
        return Collections.unmodifiableList(workers);
    }

    /** 작업자가 1명 이상이면 가동 중 */
    public boolean isActive() {
        return !workers.isEmpty();
    }

    public boolean isFull() {
        return workers.size() >= MAX_WORKERS;
    }

    public boolean hasWorker(People s) {
        return workers.contains(s);
    }

    void removeWorker(People s) {
        workers.remove(s);
    }

    /** 오늘 예상 생산량: 작업자마다 BASE_OUTPUT x 체력 / 100 (정수 버림) */
    public int expectedOutput() {
        int total = 0;
        for (People s : workers) {
            total += BASE_OUTPUT * s.getHp() / People.MAX_HP;
        }
        return total;
    }

    /** 자신이 만드는 자원을 resources에 더한다. */
    public abstract void produce(Map<String, Integer> resources);

    /** 화면 표시용 이름 (예: 농장) */
    public abstract String getTypeName();

    /** CSV 저장용 코드 (예: FARM) */
    public abstract String getTypeCode();

    @Override
    public String toString() {
        return id + ". " + getTypeName() + (isActive() ? " (가동)" : " (중지)");
    }
}