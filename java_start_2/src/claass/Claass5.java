package claass;

public class Claass5
{
    public static void main(String[] args)
    {
        int nVar = 7;
        int nResult;

        try
        {
            nResult = 7/nVar;
        }
        catch(ArithmeticException e)
        {
            System.out.println("failed");
        }
        finally
        {
            System.out.println("good bye");
        }
    }
}
