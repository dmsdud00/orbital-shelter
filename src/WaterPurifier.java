import java.util.Map;

/** [정수기]
 * 식수를 생산한다. 
 */
public class WaterPurifier extends Facility {

    /** 오늘 WATER 생산량을 resources에 더한다. */
    public WaterPurifier(int id) {
        super(id);
    }   

    /** 시설 타입 이름 (화면 표시용) */
    @Override
    public void produce(Map<String, Integer> resources) {
        resources.merge(Station.WATER, expectedOutput(), Integer::sum);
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