/**
 * [게임 규칙 위반 예외 처리]
 * 자원 부족, 없는 번호, 정원 초과 등을 알리는 검사 예외.
 * Station 로직 클래스가 던지고, Main(화면)이 잡아서 안내 메시지를 출력한다.
 */

public class GameException extends Exception {

    public GameException(String message) {
        super(message);
    }
}