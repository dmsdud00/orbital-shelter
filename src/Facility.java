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

    /** 시설 하나에 배치할 수 있는 최대 인원 */
    public static final int MAX_WORKERS = 3;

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

    /** 작업자 수가 MAX_WORKERS 이상이면 더 배치할 수 없다. */
    public boolean isFull() {
        return workers.size() >= MAX_WORKERS;
    }

    /** 작업자 s가 배치돼 있는지 확인 */
    public boolean hasWorker(People s) {
        return workers.contains(s);
    }

    /** 배치는 Station을 거쳐서만 한다 (같은 패키지에서만 호출 가능). */
    void addWorker(People s) throws GameException {
        if (isFull()) {
            throw new GameException(getTypeName() + " " + id + "번은 정원(" + MAX_WORKERS + "명)이 찼습니다.");
        }
        workers.add(s);
    }

    /** 배치는 Station을 거쳐서만 해제한다 (같은 패키지에서만 호출 가능). */
    void removeWorker(People s) {
        workers.remove(s);
    }

    /** 오늘 예상 생산량
     * 작업자마다 기본 생산량 x 체력 / 100 (정수 버림) */
    public int expectedOutput() {
        int total = 0;
        for (People s : workers) {
            total += getBaseOutput() * s.getHp() / People.MAX_HP;
        }
        return total;
    }

    /** 체력 100인 작업자 1명의 하루 생산량 (시설 종류마다 다름) */
    public abstract int getBaseOutput();

    /** 자신이 만드는 자원을 resources에 더한다. */
    public abstract void produce(Map<String, Integer> resources);

    /** 화면 표시용 이름 (예: 농장) */
    public abstract String getTypeName();

    /** CSV 저장용 코드 (예: FARM) */
    public abstract String getTypeCode();

    /** 시설 정보 표시용 문자열 (예: 1. 농장 (가동)) */
    @Override
    public String toString() {
        return id + ". " + getTypeName() + (isActive() ? " (가동)" : " (중지)");
    }
}