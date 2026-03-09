package loop.ex;

public class WhileEx3
{
    public static void main(String[] args)
    {
        int sum = 0;
        int i = 0;
        int max = 100;

        while(i < max)
        {
            i++;
            sum = sum + i;
        }
        System.out.println("max: " + max);
        System.out.println(sum);
    }
}
