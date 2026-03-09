package claass;

public class Claass2
{
    public static void main(String[] args)
    {
        A Test = new A();
        Test.SetPrint(11);
    }
}

class A
{
    private int m_nVar;

    public void SetPrint(int nVar)
    {
        this.m_nVar = nVar;
        this.Print();
    }

    public void Print()
    {
        System.out.println("m_nVar : " + m_nVar);
    }
}