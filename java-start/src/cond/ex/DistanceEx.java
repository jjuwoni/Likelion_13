package cond.ex;

public class DistanceEx
{
    public static void main(String[] args)
    {
        int distance = 165;

        if(distance <= 1)
        {
            System.out.println("take a walk");
        }
        else if(distance <= 10)
        {
            System.out.println("take a bike");
        }
        else if(distance <= 100)
        {
            System.out.println("take a car");
        }
        else
        {
            System.out.println("take a plane");
        }
    }
}
