/**
 * [배급 정책]
 * 하루에 생존자 한 명이 얼마나 소비하고, 체력이 얼마나 바뀌는지를 정한다.
 * Station은 정책의 종류를 모른 채 이 인터페이스로만 호출한다.
 * 새 정책을 추가해도 Station 코드는 바뀌지 않는다.
 */

public interface RationPolicy {

    /** CSV 저장용 이름 (예: EvenRation) */
    String getName();

    /** 화면 표시용 이름 (예: 균등 배급) */
    String getLabel();

    /** 생존자 s가 하루에 소비하는 자원 양. 
     * resource는 Station.FOOD 또는 Station.WATER */
    int consumption(People s, boolean working, String resource);

    /** 생존자 s의 하루 체력 변화량. 
     * sufficient는 식량·식수가 모두 충분했는지 여부 */
    int hpDelta(People s, boolean working, boolean sufficient);
}