package cond;

public class CondOp2
{
    public static void main(String[] args)
    {
        int age = 8;
        String status = (age >= 18) ? "adult" : "minor";

        System.out.println("age: " + age + ", status: " + status);
    }
}
