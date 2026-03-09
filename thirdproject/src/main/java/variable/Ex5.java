package variable;

public class Ex5
{
    public static void main(String[] args)
    {
        int a = 0;
        int sum = 0;
        for( ; a <= 100; a+=2)
        {
            sum = sum + a;
        }
        System.out.println(sum);
    }
}
