import java.util.Map;

/** [정수시설]
 * 식수를 생산한다.
 * 작업자 1명당 하루 식수 8 x (체력 / 100)
 * 정수공은 2배
 */

public class WaterPurifier extends Facility {

    /** 오늘 WATER 생산량을 resources에 추가 */
    public WaterPurifier(int id) {
        super(id);
    }   

    /** 시설 타입 이름 (화면 표시용) */
    @Override
    public void produce(Map<String, Integer> resources) {
        resources.merge(Station.WATER, expectedOutput(), Integer::sum);
    }
    
    /** 전문 직업 */
    @Override
    public Job getSpecialist() {
        return Job.PURIFIER;
    }

    /** 체력 100인 작업자 1명의 하루 생산량 */
    @Override
    public int getBaseOutput() {
        return 8;
    }

    /** 시설 타입 이름 (화면 표시용) */
    @Override
    public String getTypeName() {
        return "정수기";
    }   
    
    /** 시설 타입 코드 (저장용) */
    @Override
    public String getTypeCode() {
        return "PURIFIER";
    } 
}