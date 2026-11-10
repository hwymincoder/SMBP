import RightSidebar from './RightSidebar'

function PageColumns({ children }) {
  return (
    <div className="mx-auto flex w-full max-w-[1020px] justify-center gap-8 px-4 pt-6 pb-24">
      <div className="flex w-full max-w-[640px] min-w-0 flex-1 flex-col gap-4">{children}</div>
      <RightSidebar />
    </div>
  )
}

export default PageColumns
