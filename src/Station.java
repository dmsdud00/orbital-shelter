import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Iterator;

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

    /** 하루를 진행하고 결과를 반환한다. */

    public DayReport advanceDay() {
        
        // 0. 결과 객체를 만든다.
        DayReport report = new DayReport(day + 1);                  // 진행 후의 생존 일수

        // 1. 생산
        int foodBefore = getResource(FOOD);
        int waterBefore = getResource(WATER);

        for (Facility f : facilities) {
            if (f.isActive()) {
                f.produce(resources);
            }
        }

        report.addProduced(FOOD, getResource(FOOD) - foodBefore);
        report.addProduced(WATER, getResource(WATER) - waterBefore);

        // 2. 소비
        for (String key : new String[]{FOOD, WATER}) {
            int need = 0;
            for (People s : survivors) {
                need += policy.consumption(s, isWorking(s), key);
            }

            int have = getResource(key);
            
            if (have < need) {
                report.addConsumed(key, have);   // 실제로 줄어든 양 = 남아 있던 전부
                resources.put(key, 0);
                report.addShortage(key);
            } 
            else {
                resources.put(key, have - need);
                report.addConsumed(key, need);
            }
        }

        // 3. 체력 변화
        boolean sufficient = !report.hasShortage();
        for (People s : survivors) {
            s.changeHp(policy.hpDelta(s, isWorking(s), sufficient));
        }
        
        // 4. 사망 처리
        Iterator<People> it = survivors.iterator();
        
        while (it.hasNext()) {
            
            People s = it.next();
            
            if (s.isDead()) {
            
                Facility f = findFacilityOf(s);
            
                if (f != null) {
                    f.removeWorker(s);
                }
            
                it.remove();
                report.addDeath(s.getName());
            }
        }

        // 5. 날짜 증가
        day++;

        // 6. 게임 종료 판정
        if (survivors.isEmpty()) {
            report.setGameOver(true);       // 패배: 전원 사망
        } else if (day >= GOAL_DAYS) {
            report.setVictory(true);        // 승리: 30일 생존
        }

        // 7. 결과 반환
        return report;
    }

    // ---------------- 하루 진행 (F3) ----------------
}