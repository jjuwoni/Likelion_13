package cond.ex;

public class MoveRateEx
{
    public static void main(String[] args)
    {
        double rating = 7;

        if(rating <= 9)
        {
            System.out.println("I recommand 'about time'");
        }
        if(rating <= 8)
        {
            System.out.println("I recommend 'toy story'");
        }
        if(rating <= 7)
        {
            System.out.println("I recommend 'godzilla'");
        }
    }
}
