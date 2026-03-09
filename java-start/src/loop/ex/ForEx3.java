package loop.ex;

public class ForEx3
{
    public static void main(String[] args)
    {
        int sum = 0;
        int i;
        int max = 100;

        for(i = 0; i <= max; i++)
        {
            sum += i;
        }
        System.out.println("max: " + max);
        System.out.println(sum);
    }
}
