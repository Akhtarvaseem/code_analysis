import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Task1 {

    public static class LoanAccountService {

        public List<LoanAccount> getOverdueLoans(List<LoanAccount> accounts) {
            // FIX: Initialize the result list before adding accounts to avoid NullPointerException.
            List<LoanAccount> result = new ArrayList<>();

            for (LoanAccount account : accounts) {
                // FIX: dueDate may be null for restructured accounts, so check it before calling before().
                if (account.getDueDate() != null
                        && account.getDueDate().before(new Date())
                        && account.getOutstandingBalance() > 0) {
                    result.add(account);
                }
            }

            return result;
        }
    }


}
