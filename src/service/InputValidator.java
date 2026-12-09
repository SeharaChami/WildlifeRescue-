package service;

import exception.InvalidInputException;

public class InputValidator {
    public String requireNoEmpty(String field)throws InvalidInputException {
        return null;
    }
    public int requirePositive(int value,String field)throws InvalidInputException{
        return 0;
    }
    public boolean requireYesNo(String value,String field)throws InvalidInputException{
        return false;
    }
    public int requireInRange(String value,String field,int min,int max)throws InvalidInputException{
        return 0;
    }

}
