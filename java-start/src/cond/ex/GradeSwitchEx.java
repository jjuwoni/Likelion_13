package cond.ex;

public class GradeSwitchEx
{
    public static void main(String[] args)
    {
        String grade = "B";

        switch(grade)
        {
            case "A":
            {
                System.out.println("exellent");
                break;
            }
            case "B":
            {
                System.out.println("great");
                break;
            }
            case "C":
            {
                System.out.println("good");
                break;
            }
            case "D":
            {
                System.out.println("bad");
                break;
            }
            case "F":
            {
                System.out.println("fail");
                break;
            }
            default:
            {
                System.out.println("wrong");
                break;
            }
        }
    }
}
