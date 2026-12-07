package kz.ffloppa.create_distant_communications.data;

public class RecievedData<T extends DataType> {
    private T data;

    public void create(T data) {
        this.data = data;
    }

    public T getData() {
        return data;
    }

}
