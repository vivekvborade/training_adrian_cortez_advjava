 
class MyThread extends Thread
{
    static int turn = 3;
 
    int myTurn;
 
    MyThread(String name, int priority, int order)
    {
        setName(name);
        setPriority(priority);
        myTurn = order;
      
    }
 
    public void run()
    {
        try
        {
            synchronized(MyThread.class)
            {
                while(turn != myTurn) // 0 != 10
                {
                    MyThread.class.wait();
                }
            }
 
            // Execute the task
            System.out.println(
                getName() + " Started. Priority: " + getPriority()
            );
         
            for(int i = 1; i <= 5; i++)
            {
                System.out.println(getName() + " : " + i);
                Thread.sleep(2000);
            }
 
            System.out.println(getName() + " Completed.");
 
            // Notify the next thread
            synchronized(MyThread.class)
            {
                turn--;
                MyThread.class.notifyAll();
            }
        }
        catch(InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
    }
}
 
//----------------------------------------------------
//t1 t2. t3  |
 
//----------------------------------------------------
 
class Main
{
    public static void main(String args[])
    {
        MyThread t1 = new MyThread(
            "Low Priority", Thread.MIN_PRIORITY, 1
        );
 
        MyThread t2 = new MyThread(
            "Normal Priority", Thread.NORM_PRIORITY, 2
        );
 
        MyThread t3 = new MyThread(
            "High Priority", Thread.MAX_PRIORITY, 3
        );
 
        t1.start();
        t2.start();
        t3.start();
    }
}
 
 