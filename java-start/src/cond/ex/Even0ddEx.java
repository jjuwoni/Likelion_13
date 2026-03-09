package cond.ex;

public class Even0ddEx
{
    public static void main(String[] args)
    {
        int x = 3;
        String y = (x % 2 == 0) ? "even" : "odd";
        System.out.println("x = "+ x +", " + y);
    }
}
