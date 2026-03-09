package array.ex;

public class ArrayEx1Ref
{
    public static void main(String[] args)
    {
        int[] arr = {90, 80, 70, 60, 50};
        int sum = 0;
        int i;
        for(i=0; i<arr.length; i++)
        {
            sum = sum + arr[i];
        }

        System.out.println("점수 총합: " + sum);
        System.out.println("점수 평균: " + (double)sum/arr.length);
    }
}
