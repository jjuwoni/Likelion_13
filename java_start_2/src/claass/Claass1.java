package claass;

public class Claass1
{
    public static void main(String[] args)
    {
        Book JavaBook = new Book();
        JavaBook.SetTitle("Java Programming");
        System.out.println("Book Title: " + JavaBook.GetTitle());

        JavaBook.m_strPublisher = "Now Communication";
        System.out.println("Publisher: " + JavaBook.m_strPublisher);
    }
}
class Book
{
    String m_strTitle;
    int m_nPage;
    String m_strPublisher;
    int m_nPrice;

    void SetTitle(String strTitle)
    {
        m_strTitle = strTitle;
    }

    String GetTitle()
    {
        return m_strTitle;
    }

    void SetPage(int nPage)
    {
        m_nPage = nPage;
    }

    int GetPage()
    {
        return m_nPage;
    }

    void SetPublisher(String strPublisher)
    {
        m_strPublisher = strPublisher;
    }

    String GetPublisher()
    {
        return m_strPublisher;
    }
    void SetPrice(int nPrice)
    {
        m_nPrice = nPrice;
    }
}
