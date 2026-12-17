package ru.ulstu.tracker.tasks;

/** Статусы задачи в порядке рабочего процесса. */
public enum TaskStatus {
    BACKLOG,
    TODO,
    IN_PROGRESS,
    IN_REVIEW,
    DONE;

    /** Допустим переход только в соседний статус (вперёд или назад). */
    public boolean canMoveTo(TaskStatus target) {
        return target != null && Math.abs(target.ordinal() - ordinal()) == 1;
    }
}
