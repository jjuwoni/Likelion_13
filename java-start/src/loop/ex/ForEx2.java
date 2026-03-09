package loop.ex;

public class ForEx2
{
    public static void main(String[] args)
    {
        int num = 1;
        int i;
        int amount = 0;

        for(i = 0; ; i++)
        {
            if(num % 2 == 0)
            {
                System.out.println(num);
                amount++;
            }
            num++;
            if(amount == 10)
            {
                break;
            }
        }
    }
}
