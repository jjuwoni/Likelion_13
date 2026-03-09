package loop.ex;

public class WhileEx2
{
    public static void main(String[] args)
    {
        int num = 1;
        int i = 0;
        int amount = 0;
        while(amount < 10)
        {
            if(num % 2 == 0)
            {
                System.out.println(num);
                i++;
            }
            num++;
            if(i == 10)
            {
                break;
            }
        }
    }
}
