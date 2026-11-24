package main.interfaces;

import main.model.Student;

/**
 * Eligible Interface
 * Milestone 1 requirement: Contract for resource borrowing eligibility checks.
 * Implementing classes verify whether a given student satisfies the requirements
 * (such as active borrowing limit, account status, and department authorization)
 * to reserve a specific campus resource.
 */
public interface Eligible {
    /**
     * Checks if a student is eligible to borrow/access this resource.
     *
     * @param student The student requesting the resource.
     * @return true if the student meets all eligibility criteria; false otherwise.
     */
    boolean isEligible(Student student);
}