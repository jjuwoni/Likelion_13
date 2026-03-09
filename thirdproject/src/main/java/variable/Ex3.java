package variable;

public class Ex3
{
    public static void main(String[] args)
    {
        int temp = 25;

        if(temp >28)
        {
            System.out.println("반팔을 입으세요.");
        }
        else if(temp >= 20 && temp <= 27)
        {
            System.out.println("얇은 긴팔을 입으세요.");
        }
        else if(temp >= 10 && temp <= 19)
        {
            System.out.println("자켓을 챙기세요.");
        }
        else
        {
            System.out.println("두꺼운 옷을 입으세요.");
        }
    }
}
