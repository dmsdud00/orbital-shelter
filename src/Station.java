import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * [궤도 대피소(정거장) 전체 상태와 게임 규칙을 관리하는 핵심 클래스]
 * 규칙: 이 클래스 안에서는 System.out과 Scanner를 쓰지 않는다.
 *      결과는 반환값(DayReport)이나 예외(GameException)로만 알린다.
 */

public class Station {

    /* 자원 키 이름 */
    public static final String FOOD = "food";
    public static final String WATER = "water";

    /* 게임 규칙 상수 */
    public static final int MAX_SURVIVORS = 10;
    public static final int START_RESOURCE = 30;
    public static final int START_SURVIVORS = 2;
    public static final int GOAL_DAYS = 30;                     // 30일 생존 시 승리

    /* 게임 상태 */
    private int day;                                            // 생존 일수
    private final HashMap<String, Integer> resources = new HashMap<>();
    private final ArrayList<People> survivors = new ArrayList<>();
    private final ArrayList<Facility> facilities = new ArrayList<>();
    private RationPolicy policy;
    private int nextSurvivorId = 1;
    private int nextFacilityId = 1;

    /** [새 게임 시작 상태]
     * 식량 30, 식수 30, 생존자 2명, 농장(1번 배치), 정수기(2번 배치) */

    public Station() {
        day = 0;
        resources.put(FOOD, START_RESOURCE);
        resources.put(WATER, START_RESOURCE);
        policy = new EvenRation();

        for (int i = 1; i <= START_SURVIVORS; i++) {
            survivors.add(new People(nextSurvivorId++, "생존자" + i));
        }

        Facility farm = new Farm(nextFacilityId++);
        Facility purifier = new WaterPurifier(nextFacilityId++);
        facilities.add(farm);
        facilities.add(purifier);

        try {
            farm.addWorker(survivors.get(0));
            purifier.addWorker(survivors.get(1));
        } catch (GameException e) {
            // 시작 상태에서는 일어날 수 없는 오류: 일어나면 코드 버그
            throw new IllegalStateException("시작 상태 구성 오류", e);
        }
    }

    // ---------------- 조회 ----------------

    public int getDay() {
        return day;
    } // 오늘이 몇 일째인지 (1~30)

    public int getResource(String key) {
        return resources.getOrDefault(key, 0);
    } // 자원 보유량 조회 (FOOD, WATER)

    public List<People> getSurvivors() {
        return Collections.unmodifiableList(survivors);
    } // 생존자 목록 조회 (배치 여부 상관 없음)

    public List<Facility> getFacilities() {
        return Collections.unmodifiableList(facilities);
    } // 시설 목록 조회

    public RationPolicy getPolicy() {
        return policy;
    } // 배급 정책 조회

    /** 승리(30일 생존) 또는 패배(전원 사망)로 게임이 끝났는지 */
    public boolean isFinished() {
        return survivors.isEmpty() || day >= GOAL_DAYS;
    }

    /** 불러오기와 테스트에서 자원 값을 직접 맞출 때 사용 (같은 패키지에서만) */
    void setResource(String key, int amount) {
        resources.put(key, Math.max(0, amount));
    }

    /** 생존자가 어느 시설에든 배치돼 있으면 "작업 중" */
    public boolean isWorking(People s) {
        return findFacilityOf(s) != null;
    }

    /** 생존자가 배치된 시설. 대기 중이면 null */
    public Facility findFacilityOf(People s) {
        for (Facility f : facilities) {
            if (f.hasWorker(s)) {
                return f;
            }
        }
        return null;
    }

    // ---------------- 하루 진행 (F3) ----------------

    /**
     * 하루를 진행하고 결과를 반환한다.
     * 직접 구현하는 부분입니다. 아래 순서를 주석으로 남겨 두었습니다.
     */
    
    public DayReport advanceDay() {
        // 0. 결과 객체를 만든다. 진행 후 일수는 day + 1
        //    DayReport report = new DayReport(day + 1);

        // 1. (F7 천문 이벤트 자리) 이번 제출에서는 비워 둔다.

        // 2. 생산: 가동 중(isActive)인 시설마다 produce(resources) 호출.
        //    생산량 기록: 호출 전 food/water 값을 저장해 두고, 호출 후 차이를
        //    report.addProduced(FOOD, ...), report.addProduced(WATER, ...) 로 남긴다.

        // 3~4. 자원별 소비: FOOD, WATER 각각에 대해
        //    need = 생존자마다 policy.consumption(s, isWorking(s), 자원)을 더한 값
        //           (균등 배급이면 식량 1인당 3, 식수 1인당 5)
        //    보유량 < need  -> 실제로 줄어든 양(보유량)을 addConsumed, 자원을 0으로, report.addShortage(자원)
        //    보유량 >= need -> need만큼 빼고 addConsumed(need)
        //    힌트: for (String key : new String[]{FOOD, WATER}) { ... } 로 두 자원을 같은 코드로 처리

        // 5. 체력 변화: sufficient = 부족한 자원이 하나도 없음 (!report.hasShortage())
        //    생존자마다 s.changeHp(policy.hpDelta(s, isWorking(s), sufficient))
        //    주의: 이 단계는 사망 처리(6)보다 먼저. 그래야 isWorking이 정확하다.

        // 6. 사망 처리: isDead()인 생존자를
        //    (1) 배치된 시설이 있으면 그 시설의 removeWorker(s)
        //    (2) survivors 목록에서 제거
        //    (3) report.addDeath(s.getName())
        //    주의: for-each로 돌면서 survivors.remove()를 하면 ConcurrentModificationException.
        //          Iterator의 remove()를 쓰거나, 사망자를 별도 리스트에 모은 뒤 지운다.

        // 7. day++

        // 8. 게임 종료 판정
        //    survivors가 비었으면 report.setGameOver(true)        (패배)
        //    아니고 day >= GOAL_DAYS 이면 report.setVictory(true) (승리)

        // 9. return report;

        throw new UnsupportedOperationException("advanceDay()를 구현하세요");
    }
}