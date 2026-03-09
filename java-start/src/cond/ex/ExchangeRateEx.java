package cond.ex;

public class ExchangeRateEx
{
    public static void main(String[] args)
    {
        int dollar = 0;
        int amount = dollar*1300;

        if(dollar < 0)
        {
            System.out.println("wrong");
        }
        else if(dollar == 0)
        {
            System.out.println("no balance");
        }
        else
        {
            System.out.println("exchange amount is " + amount);
        }
    }
}
