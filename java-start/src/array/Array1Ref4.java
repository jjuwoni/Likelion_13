package array;

public class Array1Ref4
{
    public static void main(String[] args)
    {
        int[] students = {90, 80, 70, 60, 50, 40, 30}; //배열 생성과 초기화

        //변수 값 사용
        for(int i=0; i<students.length; i++)
        {
            System.out.println("students" + (i + 1) + " score ="  + students[i]);
        }

    }
}
