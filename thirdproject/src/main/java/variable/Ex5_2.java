package variable;

public class Ex5_2
{
    public static void main(String[] args)
    {
        int a = 0;
        int sum = 0;
        for( ; a <= 100; a++)
        {
            if(a%2==0)
                sum = sum + a;
        }
        System.out.println(sum);
    }
}
