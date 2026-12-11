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
    public static final int RECRUIT_FOOD = 10;                  // 영입 비용 (식량, 일반 주민)
    public static final int RECRUIT_SPECIALIST_FOOD = 15;       // 영입 비용 (식량, 농부·정수공)
    public static final int BUILD_FOOD = 15;                    // 건설 비용 (식량)
    public static final int BUILD_WATER = 15;                   // 건설 비용 (식수)
    public static final int HARDER_EVERY_DAYS = 5;              // 이 일수마다 1인당 식수 소비 +1 (별에 가까워짐)

    /* 게임 상태 */
    private int day;                                            // 생존 일수
    private final HashMap<String, Integer> resources = new HashMap<>();
    private final ArrayList<People> survivors = new ArrayList<>();
    private final ArrayList<Facility> facilities = new ArrayList<>();
    private RationPolicy policy;
    private int nextPeopleId = 1;
    private int nextFacilityId = 1;

    /** [새 게임 시작 상태]
     * 식량 30, 식수 30, 생존자 2명, 농장(1번 배치), 정수기(2번 배치) */
    public Station() {
        day = 0;
        resources.put(FOOD, START_RESOURCE);
        resources.put(WATER, START_RESOURCE);
        policy = new EvenRation();

        for (int i = 1; i <= START_SURVIVORS; i++) {
            survivors.add(new People(nextPeopleId++, "생존자" + i));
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

    /** [불러오기 전용] 빈 상태. SaveManager가 파일 내용으로 채운다. */
    private Station(boolean blank) {
        day = 0;
        resources.put(FOOD, 0);
        resources.put(WATER, 0);
        policy = new EvenRation();
    }

    /** 불러오기용 빈 Station (같은 패키지에서만) */
    static Station createEmpty() {
        return new Station(true);
    }

    // ---------------- 불러오기 지원 (같은 패키지에서만) ----------------

    void setDay(int day) {
        this.day = day;
    }

    void setPolicy(RationPolicy policy) {
        this.policy = policy;
    }

    void addLoadedPeople(People p) {
        survivors.add(p);
        nextPeopleId = Math.max(nextPeopleId, p.getId() + 1);
    }

    void addLoadedFacility(Facility f) {
        facilities.add(f);
        nextFacilityId = Math.max(nextFacilityId, f.getId() + 1);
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

    /** 번호로 생존자 찾기 */
    public People findPeople(int id) throws GameException {
        for (People p : survivors) {
            if (p.getId() == id) {
                return p;
            }
        }
        // 없으면 예외
        throw new GameException("해당 번호의 생존자가 없습니다: " + id);
    }

    /** 번호로 시설 찾기 */
    public Facility findFacility(int id) throws GameException {
        for (Facility f : facilities) {
            if (f.getId() == id) {
                return f;
            }
        }
        // 없으면 예외
        throw new GameException("해당 번호의 시설이 없습니다: " + id);
    }

    // ---------------- 생존자 관리 (F1) ----------------
    // 원칙: 검사를 모두 통과한 뒤에만 상태를 바꾼다.

    /** 직업별 영입 비용 (식량) */
    public static int recruitCost(Job job) {
        return (job == Job.GENERAL) ? RECRUIT_FOOD : RECRUIT_SPECIALIST_FOOD;
    }

    /** 메뉴 번호로 직업 고르기: 1 = 일반, 2 = 농부, 3 = 정수공 */
    public static Job jobOf(int choice) throws GameException {
        switch (choice) {
            case 1:
                return Job.GENERAL;
            case 2:
                return Job.FARMER;
            case 3:
                return Job.PURIFIER;
            default:
                throw new GameException("1(일반), 2(농부), 3(정수공) 중에서 선택하세요.");
        }
    }

    // ---------------- 난이도와 대피소 규모 ----------------

    /** 오늘 1인당 추가 식수 소비량. 5일마다 1씩 늘어난다 (별에 가까워져 갈증 증가) */
    public int getExtraNeed() {
        return day / HARDER_EVERY_DAYS;
    }

    /** 오늘 소비량이 늘어난 날인지 (5일째, 10일째, ...) */
    public boolean becameHarderToday() {
        return day > 0 && day % HARDER_EVERY_DAYS == 0;
    }

    /** 생존자 수로 정하는 대피소 규모 (타이쿤 요소: 사람이 늘수록 발전) */
    public String getShelterLevel() {
        int n = survivors.size();
        if (n >= 9) {
            return "궤도 정착지";
        } else if (n >= 6) {
            return "궤도 기지";
        } else if (n >= 4) {
            return "소형 대피소";
        }
        return "임시 대피소";
    }

    /** [영입] 일반 주민 */
    public People recruit(String name) throws GameException {
        return recruit(name, Job.GENERAL);
    }

    /** [영입] 이름 검사, 수용 인원, 직업별 식량 차감. 새 생존자는 대기 상태 */
    public People recruit(String name, Job job) throws GameException {
        if (job == null) {
            throw new GameException("직업을 선택하세요.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new GameException("이름을 입력하세요.");
        }
        name = name.trim();
        if (name.contains(",")) {
            throw new GameException("이름에 쉼표(,)는 쓸 수 없습니다.");
        }
        for (People p : survivors) {
            if (p.getName().equals(name)) {
                throw new GameException("이미 있는 이름입니다: " + name);
            }
        }
        if (survivors.size() >= MAX_SURVIVORS) {
            throw new GameException("수용 인원(" + MAX_SURVIVORS + "명)이 가득 찼습니다.");
        }
        int cost = recruitCost(job);
        if (getResource(FOOD) < cost) {
            throw new GameException(job.getLabel() + " 영입에 식량이 부족합니다. 필요 " + cost
                    + ", 보유 " + getResource(FOOD));
        }

        People p = new People(nextPeopleId++, name, People.MAX_HP, job);
        survivors.add(p);
        resources.put(FOOD, getResource(FOOD) - cost);
        return p;
    }

    /** [추방] 배치돼 있으면 먼저 해제한 뒤 목록에서 제거 */
    public People expel(int id) throws GameException {
        People p = findPeople(id);
        Facility f = findFacilityOf(p);
        if (f != null) {
            f.removeWorker(p);
        }
        survivors.remove(p);
        return p;
    }

    // ---------------- 시설 관리 (F2) ----------------

    /** [건설] */
    public Facility build(int type) throws GameException {

        // 1. 타입 검사 : 1(농장) 또는 2(정수기)만 허용
        if (type != 1 && type != 2) {
            throw new GameException("1(농장) 또는 2(정수기)를 선택하세요.");
        }

        // 2. 자원 검사 : 식량 15, 식수 15 이상 확인
        if (getResource(FOOD) < BUILD_FOOD || getResource(WATER) < BUILD_WATER) {
            throw new GameException("자원이 부족합니다. 필요 식량 " + BUILD_FOOD + "·식수 " + BUILD_WATER
                    + ", 보유 식량 " + getResource(FOOD) + "·식수 " + getResource(WATER));
        }

        // 3. 시설 생성
        Facility f = (type == 1) ? new Farm(nextFacilityId++) : new WaterPurifier(nextFacilityId++);
        facilities.add(f);
        
        // 4. 자원 차감
        resources.put(FOOD, getResource(FOOD) - BUILD_FOOD);
        resources.put(WATER, getResource(WATER) - BUILD_WATER);
        return f;
    }

    /** [배치] 대기 중인 생존자만, 시설 정원 안에서 */
    public void assign(int peopleId, int facilityId) throws GameException {
        People p = findPeople(peopleId);
        Facility f = findFacility(facilityId);
        Facility current = findFacilityOf(p);
        if (current != null) {
            throw new GameException(p.getName() + "은(는) 이미 " + current.getTypeName() + " "
                    + current.getId() + "번에 배치돼 있습니다. 먼저 배치를 해제하세요.");
        }
        f.addWorker(p);                     // 정원 초과면 여기서 GameException
    }

    /** [배치 해제] 대기 상태로. 작업자가 없어진 시설은 자동으로 중지 */
    public void unassign(int peopleId) throws GameException {
        People p = findPeople(peopleId);
        Facility f = findFacilityOf(p);
        if (f == null) {
            throw new GameException(p.getName() + "은(는) 대기 중입니다.");
        }
        f.removeWorker(p);
    }

    // ---------------- 하루 진행 (F3) ----------------

    /** [하루 진행] 하루를 진행하고 결과를 반환한다. */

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

        // 2. 소비 (자원별)
        for (String key : new String[]{FOOD, WATER}) {
            int need = 0;
            for (People p : survivors) {
                need += policy.consumption(p, isWorking(p), key) + (key.equals(WATER) ? getExtraNeed() : 0);   // 추가 소비는 식수만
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
}