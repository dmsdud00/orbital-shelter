import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * [시설]
 * 모든 시설의 공통 부모(추상 클래스).
 * 어떤 자원을 만드는지는 하위 클래스가 produce()로 정한다 (다형성).
 * 작업자가 1명 이상이면 가동, 0명이면 중지.
 * 생산량 = 작업자마다 (기본 생산량 x 체력 / 100), 전문 직업이면 2배.
 */

public abstract class Facility {

    /** 시설당 배치 가능한 최대 인원 */
    public static final int MAX_WORKERS = 3;

    /** 전문 직업 생산 배율 (%)) */
    public static final int SPECIALIST_BONUS_PERCENT = 200;

    private final int id;
    private final ArrayList<People> workers = new ArrayList<>();

    protected Facility(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    /** 작업자 목록 반환 */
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

    /** 작업자 p가 배치돼 있는지 확인 */
    public boolean hasWorker(People p) {
        return workers.contains(p);
    }

    void addWorker(People p) throws GameException {
        if (isFull()) {
            throw new GameException(getTypeName() + " " + id + "번은 정원(" + MAX_WORKERS + "명)이 찼습니다.");
        }
        workers.add(p);
    }

    /** 배치는 Station을 거쳐서만 해제한다 (같은 패키지에서만 호출 가능). */
    void removeWorker(People p) {
        workers.remove(p);
    }

    /** 오늘 예상 생산량
     * 작업자마다 기본 생산량 x 체력 / 100 (정수 버림) 
     * */
    public int expectedOutput() {
        int total = 0;
        for (People p : workers) {
            int output = getBaseOutput() * p.getHp() / 100;
            if (p.getJob() == getSpecialist()) {
                output = output * SPECIALIST_BONUS_PERCENT / 100;
            }
            total += output;
        }
        return total;
    }

    /** 이 시설의 전문 직업 (농장 = 농부, 정수기 = 정수공) */
    public abstract Job getSpecialist();

    /** 체력 100인 작업자 1명의 하루 생산량 */
    public abstract int getBaseOutput();

    /** 오늘 생산량을 resources에 추가 */
    public abstract void produce(Map<String, Integer> resources);

    /** 시설 타입 이름 (화면 표시용) */
    public abstract String getTypeName();

    /** 시설 타입 코드 (저장용) */
    public abstract String getTypeCode();

    /** 시설 정보 표시용 문자열 (예: [1] 농장 (가동)) */
    @Override
    public String toString() {
        return "[" + id + "]" + getTypeName() + (isActive() ? " (가동)" : " (중지)");
    }
}