import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * [콘솔 화면]
 * 입력을 받고 Station을 호출한 뒤 결과를 출력하는 일만 한다.
 * 게임 규칙은 모두 Station에 있다.
 */
public class Main {

    private static final Scanner sc = new Scanner(System.in);
    private static final SaveManager saveManager = new SaveManager();
    private static Station station;

    public static void main(String[] args) {
        System.out.println("==============================================");
        System.out.println("   30일의 궤도 (Orbital-Shelter)");
        System.out.println("   지구 궤도의 작은 대피소에서 30일을 버티세요.");
        System.out.println("==============================================");
        station = new Station();

        while (true) {
            printHeader();
            System.out.println("1. 생존자 관리   2. 시설 관리   3. 하루 진행   4. 현황 조회");
            System.out.println("5. 저장          6. 불러오기    0. 종료");
            int choice = readInt("선택> ");

            try {
                switch (choice) {
                    case 1: survivorMenu(); break;
                    case 2: facilityMenu(); break;
                    case 3: advanceDay(); break;
                    case 4: showStatus(); break;
                    case 5: save(); break;
                    case 6: load(); break;
                    case 0:
                        if (confirm("저장하고 종료할까요? (y/n) ")) {
                            save();
                        }
                        System.out.println("게임을 종료합니다.");
                        return;
                    default:
                        System.out.println("[안내] 0~6 사이의 번호를 입력하세요.");
                }
            } catch (GameException e) {
                System.out.println("[안내] " + e.getMessage());
            }
        }
    }

    // ---------------- 메뉴 ----------------

    private static void survivorMenu() throws GameException {
        System.out.println("\n[생존자 관리] 1. 영입  2. 목록  3. 추방  0. 뒤로");
        int c = readInt("선택> ");
        switch (c) {
            case 1:
                System.out.println("직업: 1. 일반 (식량 " + Station.RECRUIT_FOOD + ")  2. 농부  3. 정수공 (식량 "
                        + Station.RECRUIT_SPECIALIST_FOOD + ", 전문 시설에서 생산 2배)");
                Job job = Station.jobOf(readInt("직업> "));
                String name = readLine("이름> ");
                People p = station.recruit(name, job);
                System.out.println("영입 완료: " + p + " - 대기 중 (식량 -" + Station.recruitCost(job) + ")");
                break;
            case 2:
                printSurvivors(station.getSurvivors());
                break;
            case 3:
                int id = readInt("추방할 생존자 번호> ");
                People target = station.findPeople(id);
                if (confirm(target.getName() + "을(를) 추방할까요? (y/n) ")) {
                    station.expel(id);
                    System.out.println("추방했습니다: " + target.getName());
                }
                break;
            case 0:
                break;
            default:
                System.out.println("[안내] 0~3 사이의 번호를 입력하세요.");
        }
    }

    private static void facilityMenu() throws GameException {
        System.out.println("\n[시설 관리] 1. 건설  2. 목록  3. 생존자 배치  4. 배치 해제  0. 뒤로");
        int c = readInt("선택> ");
        switch (c) {
            case 1:
                System.out.println("건설 비용: 식량 " + Station.BUILD_FOOD + " + 식수 " + Station.BUILD_WATER);
                int type = readInt("종류 (1 농장, 2 정수기)> ");
                Facility f = station.build(type);
                System.out.println("건설 완료: " + f + " - 생존자를 배치해야 가동됩니다.");
                break;
            case 2:
                printFacilities();
                break;
            case 3:
                int pid = readInt("생존자 번호> ");
                int fid = readInt("시설 번호> ");
                station.assign(pid, fid);
                System.out.println("배치 완료: " + station.findPeople(pid).getName() + " -> "
                        + station.findFacility(fid));
                break;
            case 4:
                int uid = readInt("배치 해제할 생존자 번호> ");
                station.unassign(uid);
                System.out.println("배치 해제: " + station.findPeople(uid).getName() + " - 대기 중");
                break;
            case 0:
                break;
            default:
                System.out.println("[안내] 0~4 사이의 번호를 입력하세요.");
        }
    }

    private static void advanceDay() {
        if (station.isFinished()) {
            System.out.println("[안내] 게임이 이미 끝났습니다.");
            offerNewGame();
            return;
        }
        DayReport r = station.advanceDay();

        System.out.println("\n----- " + r.getDay() + "일차 결과 -----");
        System.out.println("생산: 식량 +" + r.getProduced(Station.FOOD) + ", 식수 +" + r.getProduced(Station.WATER));
        System.out.println("소비: 식량 -" + r.getConsumed(Station.FOOD) + ", 식수 -" + r.getConsumed(Station.WATER)
                + " (" + station.getPolicy().getLabel() + ")");
        if (r.hasShortage()) {
            List<String> names = new ArrayList<>();
            for (String key : r.getShortages()) {
                names.add(label(key));
            }
            System.out.println("부족: " + String.join(", ", names) + " -> 생존자 전원 체력 감소");
        } else {
            System.out.println("자원이 충분해 체력이 회복되었습니다.");
        }
        if (!r.getDeaths().isEmpty()) {
            System.out.println("사망: " + String.join(", ", r.getDeaths()));
        }

        if (station.becameHarderToday() && !station.isFinished()) {
            System.out.println("[주의] 별에 가까워지고 있습니다! 갈증으로 인한 식수 소비 +" + station.getExtraNeed());
        }

        if (r.isGameOver()) {
            System.out.println("\n*** 게임 오버: 생존자가 모두 사망했습니다. 생존 일수 " + r.getDay() + "일 ***");
            offerNewGame();
        } else if (r.isVictory()) {
            System.out.println("\n*** 승리: " + Station.GOAL_DAYS + "일을 버텼습니다! 생존자 "
                    + station.getSurvivors().size() + "명, 대피소 규모: " + station.getShelterLevel() + " ***");
            offerNewGame();
        }
    }

    private static void offerNewGame() {
        if (confirm("새 게임을 시작할까요? (y/n) ")) {
            station = new Station();
            System.out.println("새 게임을 시작합니다.");
        }
    }

    private static void showStatus() {
        // 하루 예상 증감: 시설마다 produce()를 임시 맵에 실행해 생산량을 구한다 (다형성)
        Map<String, Integer> production = new HashMap<>();
        for (Facility f : station.getFacilities()) {
            if (f.isActive()) {
                f.produce(production);
            }
        }

        System.out.println("\n[현황] " + station.getDay() + "일차 / 목표 " + Station.GOAL_DAYS + "일, 생존자 "
                + station.getSurvivors().size() + "명, 시설 " + station.getFacilities().size()
                + "개, 정책 " + station.getPolicy().getLabel());
        for (String key : new String[]{Station.FOOD, Station.WATER}) {
            int need = 0;
            for (People p : station.getSurvivors()) {
                need += station.getPolicy().consumption(p, station.isWorking(p), key);
            }
            int delta = production.getOrDefault(key, 0) - need;
            System.out.printf("%s %3d %s 하루 예상 %+d%n", label(key), station.getResource(key),
                    bar(station.getResource(key)), delta);
        }

        if (station.getSurvivors().isEmpty()) {
            System.out.println("생존자가 없습니다.");
            return;
        }
        int c = readInt("정렬 (1 체력 높은 순, 2 체력 낮은 순, 3 이름순, 0 건너뛰기)> ");
        List<People> sorted = new ArrayList<>(station.getSurvivors());
        switch (c) {
            case 1: sorted.sort(Comparator.comparingInt(People::getHp).reversed()); break;
            case 2: sorted.sort(Comparator.comparingInt(People::getHp)); break;
            case 3: sorted.sort(Comparator.comparing(People::getName)); break;
            case 0: return;
            default:
                System.out.println("[안내] 0~3 사이의 번호를 입력하세요.");
                return;
        }
        printSurvivors(sorted);
    }

    private static void save() {
        try {
            saveManager.save(station);
            System.out.println("저장했습니다: " + SaveManager.SAVE_PATH);
        } catch (IOException e) {
            System.out.println("[오류] 저장에 실패했습니다: " + e.getMessage());
        }
    }

    private static void load() {
        try {
            station = saveManager.load();
            System.out.println("불러왔습니다: " + station.getDay() + "일차");
        } catch (NoSuchFileException e) {
            System.out.println("[안내] 저장 파일이 없습니다. 현재 게임을 유지합니다.");
        } catch (IOException e) {
            System.out.println("[오류] 파일을 읽을 수 없습니다: " + e.getMessage());
        } catch (GameException e) {
            System.out.println("[오류] 저장 파일이 손상되었습니다(" + e.getMessage() + "). 현재 게임을 유지합니다.");
        }
    }

    // ---------------- 출력 도우미 ----------------

    private static void printHeader() {
        System.out.println("\n=== " + station.getDay() + "일차 | 식량 " + station.getResource(Station.FOOD)
                + " | 식수 " + station.getResource(Station.WATER) + " | 생존자 "
                + station.getSurvivors().size() + "명 | 식수 소비 +"
                + station.getExtraNeed() + " ===");
    }

    private static void printSurvivors(List<People> list) {
        if (list.isEmpty()) {
            System.out.println("생존자가 없습니다.");
            return;
        }
        for (People p : list) {
            Facility f = station.findFacilityOf(p);
            String where = (f == null) ? "대기" : f.getTypeName() + " " + f.getId() + "번";
            System.out.println("  " + p + " - " + where);
        }
    }

    private static void printFacilities() {
        if (station.getFacilities().isEmpty()) {
            System.out.println("시설이 없습니다.");
            return;
        }
        for (Facility f : station.getFacilities()) {
            List<String> names = new ArrayList<>();
            for (People p : f.getWorkers()) {
                names.add(p.getName());
            }
            String workers = names.isEmpty() ? "없음" : String.join(", ", names);
            System.out.println("  " + f + ", 작업자: " + workers + ", 오늘 예상 생산 " + f.expectedOutput());
        }
    }

    private static String label(String key) {
        return key.equals(Station.FOOD) ? "식량" : "식수";
    }

    /** [■■■□□] 막대: 칸 하나 = 10, 최대 10칸 */
    private static String bar(int amount) {
        int filled = Math.min(10, amount / 10);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 10; i++) {
            sb.append(i < filled ? "■" : "□");
        }
        return sb.append("]").toString();
    }

    // ---------------- 입력 도우미 ----------------

    /** 숫자를 입력받는다. 숫자가 아니면 안내하고 다시 받는다. */
    private static int readInt(String prompt) {
        while (true) {
            String line = readLine(prompt);
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("[안내] 숫자를 입력하세요.");
            }
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) {                // 입력이 끝나면(Ctrl+Z / Ctrl+D) 정상 종료
            System.out.println("\n입력이 끝나 게임을 종료합니다.");
            System.exit(0);
        }
        return sc.nextLine();
    }

    private static boolean confirm(String prompt) {
        return readLine(prompt).trim().equalsIgnoreCase("y");
    }
}
