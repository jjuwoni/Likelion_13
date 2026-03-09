package loop;

public class While2_1
{
    public static void main(String[] args)
    {
        int c = 1;
        int sum = 0;

        while(c < 4)
        {
            sum = sum + c;
            c++;
            System.out.println("current number is " + sum);
        }
        /*
        sum = sum + c;
        c++;
        System.out.println("sum is " + sum);

        sum = sum + c;
        c++;
        System.out.println("sum is " + sum);

        sum = sum + c;
        c++;
        System.out.println("sum is " + sum);
         */

    }
}
